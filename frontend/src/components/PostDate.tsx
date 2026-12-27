const format = new Intl.DateTimeFormat('en-US', { day: 'numeric', month: 'short', year: 'numeric' });

export function PostDate({ value }: { value: string | null }) {
  if (!value) return <span className="date">Draft</span>;
  return (
    <time className="date" dateTime={value}>
      {format.format(new Date(value))}
    </time>
  );
}
