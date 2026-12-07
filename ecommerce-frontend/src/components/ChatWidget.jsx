import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { chatService } from '../services/chatService';
import { imgUrl, money } from '../utils/format';

const QUICK = ['Show me headphones', 'Track my order', 'Return policy', 'Payment options', 'Delivery charges'];
const LABEL = { gemini: 'Powered by Gemini ✨', huggingface: 'Powered by Hugging Face 🤗', faq: 'Instant help' };
const HELLO = { role: 'assistant', content: 'Hi! I am the Unimart assistant. Ask me about products, delivery, returns, payments or your orders.' };

/** Floating "Chat with us" assistant. Talks to POST /api/chat (Hugging Face model on the server, FAQ fallback). */
export default function ChatWidget() {
  const [open, setOpen] = useState(false);
  const [msgs, setMsgs] = useState([HELLO]);
  const [input, setInput] = useState(''); const [busy, setBusy] = useState(false); const [source, setSource] = useState('');
  const end = useRef(null);
  useEffect(() => { end.current?.scrollIntoView({ behavior: 'smooth' }); }, [msgs, busy, open]);

  const send = async (text) => {
    const t = (text ?? input).trim(); if (!t || busy) return;
    const history = [...msgs, { role: 'user', content: t }];
    setMsgs(history); setInput(''); setBusy(true);
    try {
      const payload = history.filter((m) => !m.error).slice(-8).map(({ role, content }) => ({ role, content }));
      const r = await chatService.send(payload);
      setSource(r.source); setMsgs([...history, { role: 'assistant', content: r.reply, products: r.products }]);
    } catch (e) {
      const m = e.response?.status === 429 ? 'You are sending messages too fast. Please wait a moment.' : 'Sorry, I could not reach support right now. Please try again.';
      setMsgs([...history, { role: 'assistant', content: m, error: true }]);
    } finally { setBusy(false); }
  };

  if (!open) return <button className="chat-fab" onClick={() => setOpen(true)} aria-label="Chat with us"><span className="chat-fab-face" aria-hidden>🤗</span><span>Chat with us</span></button>;
  return (
    <div className="chat-panel" role="dialog" aria-label="Chat with us">
      <div className="chat-head">
        <div className="avatar chat-face" aria-hidden>🤗</div>
        <div><b>Unimart Assistant</b><small>● Online · {LABEL[source] || 'AI assistant'}</small></div>
        <button onClick={() => setOpen(false)} aria-label="Close chat">✕</button>
      </div>
      <div className="chat-body">
        {msgs.map((m, i) => (
          <div key={i} style={{ display: 'contents' }}>
            <div className={`bubble ${m.role === 'user' ? 'me' : 'bot'}`}>{m.content}</div>
            {m.products?.length > 0 && (
              <div className="chat-products">{m.products.map((p) => (
                <Link key={p.id} to={`/products/${p.id}`} className="chat-product" onClick={() => setOpen(false)}>
                  <img src={imgUrl(p.image)} alt="" /><div><b>{p.name}</b><span>{money(p.price)}</span></div>
                </Link>))}</div>)}
          </div>))}
        {busy && <div className="bubble bot typing"><i /><i /><i /></div>}
        <div ref={end} />
      </div>
      {msgs.length < 3 && <div className="quick">{QUICK.map((q) => <button key={q} onClick={() => send(q)}>{q}</button>)}</div>}
      <form className="chat-form" onSubmit={(e) => { e.preventDefault(); send(); }}>
        <input className="input" placeholder="Type your message…" maxLength={500} value={input} onChange={(e) => setInput(e.target.value)} aria-label="Message" />
        <button disabled={busy || !input.trim()} aria-label="Send">➤</button>
      </form>
      <div className="chat-foot">{source === 'gemini' ? 'AI answers may be imperfect. Powered by Google Gemini.' : source === 'huggingface' ? 'AI answers may be imperfect. Powered by Hugging Face.' : 'Automated assistant. For order issues contact support.'}</div>
    </div>
  );
}
