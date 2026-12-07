import api from './api';

const loadScript = () => new Promise((resolve, reject) => {
  if (window.Razorpay) return resolve(true);
  const s = document.createElement('script');
  s.src = 'https://checkout.razorpay.com/v1/checkout.js';
  s.onload = () => resolve(true); s.onerror = () => reject(new Error('Could not load Razorpay'));
  document.body.appendChild(s);
});

/** Test mode: hands the payment over to <SandboxPayModal/> (mounted in CustomerLayout) and resolves/rejects with its result. */
const sandboxPrompt = (order, method) => new Promise((resolve, reject) => {
  if (!window.__sandboxPayReady) return reject({ reason: 'Payment window is not available on this page' });
  window.dispatchEvent(new CustomEvent('sandbox-pay', { detail: { order, method, resolve, reject } }));
});

export const paymentService = {
  config: () => api.get('/payments/config').then((r) => r.data),
  sandboxPay: (d) => api.post('/payments/sandbox/pay', d).then((r) => r.data),
  createOrder: (orderId) => api.post('/payments/create-order', { orderId }).then((r) => r.data),
  verify: (d) => api.post('/payments/verify', d).then((r) => r.data),
  failed: (razorpayOrderId, reason) => api.post('/payments/failed', { razorpayOrderId, reason }).then((r) => r.data),
  history: () => api.get('/payments').then((r) => r.data),
  cod: (orderId) => api.post('/payments/cod', { orderId }).then((r) => r.data),

  /**
   * Opens Razorpay Checkout for UPI, card or net banking (or the built-in test payment window while Razorpay keys are not set).
   * Resolves with the verified payment, rejects with {reason}.
   * Only the PUBLIC key id is used here - the secret stays on the server.
   */
  async pay(orderId, method = 'upi') {
    const o = await this.createOrder(orderId);
    if (o.sandbox) return sandboxPrompt(o, method);
    await loadScript();
    const block = {
      upi: { name: 'Pay with UPI', instruments: [{ method: 'upi' }] },
      card: { name: 'Debit & credit cards', instruments: [{ method: 'card' }] },
      netbanking: { name: 'Net banking', instruments: [{ method: 'netbanking' }] },
    }[method] || { name: 'Pay with UPI', instruments: [{ method: 'upi' }] };
    return new Promise((resolve, reject) => {
      const rz = new window.Razorpay({
        key: o.keyId, amount: o.amountInPaise, currency: o.currency, order_id: o.razorpayOrderId,
        name: 'Unimart', description: `Order ${o.orderNumber}`,
        prefill: { name: o.customerName, email: o.customerEmail, contact: o.customerMobile },
        theme: { color: '#2563EB' },
        config: { display: { blocks: { chosen: block }, sequence: ['block.chosen'], preferences: { show_default_blocks: true } } },
        handler: async (resp) => {
          try {
            const p = await this.verify({ razorpayOrderId: resp.razorpay_order_id, razorpayPaymentId: resp.razorpay_payment_id, razorpaySignature: resp.razorpay_signature });
            resolve(p);
          } catch (e) { reject({ reason: e.response?.data?.message || 'Verification failed', pending: /pending/i.test(e.response?.data?.message || '') }); }
        },
        modal: { ondismiss: () => reject({ reason: 'Payment cancelled', dismissed: true, orderId: o.orderId }) },
      });
      rz.on('payment.failed', (r) => { this.failed(o.razorpayOrderId, r.error?.description).catch(() => {}); });
      rz.open();
    });
  },
};
