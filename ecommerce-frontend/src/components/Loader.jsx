export default function Loader() { return <div className="loader" role="status" aria-label="Loading" />; }
export function ProductSkeletons({ n = 8 }) {
  return <div className="grid grid-products">{Array.from({ length: n }).map((_, i) => <div key={i} className="skeleton" style={{ height: 320 }} />)}</div>;
}
