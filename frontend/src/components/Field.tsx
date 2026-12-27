import { useId, type InputHTMLAttributes, type TextareaHTMLAttributes } from 'react';

interface Props extends Omit<InputHTMLAttributes<HTMLInputElement> & TextareaHTMLAttributes<HTMLTextAreaElement>, 'onChange'> {
  label: string;
  hint?: string;
  error?: string;
  multiline?: boolean;
  onChange?: (event: { target: { value: string } }) => void;
}

export function Field({ label, hint, error, multiline = false, ...control }: Props) {
  const id = useId();
  const noteId = `${id}-note`;
  const note = error ?? hint;
  const shared = {
    ...control,
    id,
    'aria-invalid': error ? true : undefined,
    'aria-describedby': note ? noteId : undefined,
  };
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      {multiline ? <textarea rows={6} {...shared} /> : <input {...shared} />}
      {note && (
        <p id={noteId} className={error ? 'field-error' : 'muted'}>
          {note}
        </p>
      )}
    </div>
  );
}
