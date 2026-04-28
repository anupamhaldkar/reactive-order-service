export default function Loader({ message = "Loading products..." }: { message?: string }) {
  return (
    <div className="loader-wrapper animate-fade-in">
      <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
        <div className="product-loader"></div>
        <div className="loader-shadow"></div>
      </div>
      <div className="loader-text">{message}</div>
    </div>
  );
}
