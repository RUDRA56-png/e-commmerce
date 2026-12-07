import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Icon from './Icon';

export default function SearchBar({ variant = 'default' }) {
  const [q, setQ] = useState(''); const nav = useNavigate();
  const submit = (e) => { e.preventDefault(); nav(`/products?q=${encodeURIComponent(q.trim())}`); };
  if (variant === 'store') {
    return (
      <form className="store-search" onSubmit={submit} role="search">
        <input placeholder="Search for products..." value={q} onChange={(e) => setQ(e.target.value)} aria-label="Search products" />
        <button type="submit" aria-label="Search"><Icon name="search" size={18} color="#fff" /></button>
      </form>
    );
  }
  return (
    <form className="search" onSubmit={submit} role="search">
      <Icon name="search" size={18} />
      <input className="input" placeholder="Search for products, categories…" value={q} onChange={(e) => setQ(e.target.value)} aria-label="Search products" />
    </form>
  );
}
