import { useMutation } from '@tanstack/react-query';
import type { FormEvent } from 'react';
import { api, fieldErrors } from '../api/client';
import { Field } from '../components/Field';
import { FormError } from '../components/FormError';
import { Honeypot } from '../components/Honeypot';

export function ContactPage() {
  const send = useMutation({ mutationFn: (message: object) => api('/engagement/messages', 'POST', message) });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    send.mutate(Object.fromEntries(new FormData(event.currentTarget)));
  }

  const errors = fieldErrors(send.error);
  return (
    <div className="page">
      <title>Contact · Swapan Bhowmik</title>
      <h1>Contact</h1>
      {send.isSuccess ? (
        <p className="notice" role="status">
          Your message arrived. Thank you.
        </p>
      ) : (
        <form onSubmit={submit} noValidate>
          <p>Your message goes only to me. I use your email address only to reply.</p>
          <Field label="Name" name="name" autoComplete="name" maxLength={80} required error={errors.name} />
          <Field
            label="Email"
            name="email"
            type="email"
            autoComplete="email"
            maxLength={254}
            required
            error={errors.email}
          />
          <Field label="Message" name="body" multiline maxLength={5000} required error={errors.body} />
          <Honeypot />
          <FormError error={send.error} />
          <button type="submit" disabled={send.isPending}>
            {send.isPending ? 'Sending…' : 'Send message'}
          </button>
        </form>
      )}
    </div>
  );
}
