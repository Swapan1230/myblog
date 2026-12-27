export function ErrorPage() {
  return (
    <main className="page">
      <title>Something broke · Swapan Bhowmik</title>
      <h1>Something broke</h1>
      <p>This page hit a problem. Reloading it usually helps.</p>
      <p>
        <button type="button" onClick={() => window.location.reload()}>
          Reload
        </button>
      </p>
    </main>
  );
}
