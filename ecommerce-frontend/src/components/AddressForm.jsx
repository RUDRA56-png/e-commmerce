import { useState } from 'react';
import toast from 'react-hot-toast';
import { addressService } from '../services/cartService';
import { errMsg } from '../services/api';

const empty = { fullName: '', mobile: '', houseNumber: '', street: '', city: '', state: '', pinCode: '', country: 'India', defaultAddress: false };

export default function AddressForm({ initial, onSaved, onCancel }) {
  const [f, setF] = useState(initial || empty); const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setF({ ...f, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });
  const submit = async (e) => {
    e.preventDefault(); setBusy(true);
    try { const a = initial?.id ? await addressService.update(initial.id, f) : await addressService.create(f); toast.success('Address saved'); onSaved(a); }
    catch (err) { toast.error(errMsg(err)); } finally { setBusy(false); }
  };
  const fields = [['fullName', 'Full name'], ['mobile', 'Mobile (10 digits)'], ['houseNumber', 'House / flat no.'], ['street', 'Street'], ['city', 'City'], ['state', 'State'], ['pinCode', 'PIN code'], ['country', 'Country']];
  return (
    <form onSubmit={submit}>
      <div className="grid grid-2">{fields.map(([k, l]) => <div key={k}><label>{l}</label><input className="input" required value={f[k]} onChange={set(k)} /></div>)}</div>
      <label style={{ display: 'flex', gap: 8, alignItems: 'center' }}><input type="checkbox" checked={f.defaultAddress} onChange={set('defaultAddress')} /> Make default</label>
      <div className="row" style={{ marginTop: 12 }}>
        <button className="btn" disabled={busy}>{busy ? 'Saving…' : 'Save address'}</button>
        {onCancel && <button type="button" className="btn btn-outline" onClick={onCancel}>Cancel</button>}
      </div>
    </form>
  );
}
