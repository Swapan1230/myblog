import { useMutation, useQueryClient } from '@tanstack/react-query';
import type { FormEvent } from 'react';
import { api, fieldErrors } from '../api/client';
import { Field } from '../components/Field';
import { FormError } from '../components/FormError';

export function SignIn() {
  const client = useQueryClient();
  const signIn = useMutation({
    mutationFn: (credentials: object) => api('/identity/sign-in', 'POST', credentials),
    onSuccess: () => client.resetQueries({ queryKey: ['admin'] }),
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    signIn.mutate(Object.fromEntries(new FormData(event.currentTarget)));
  }

  const errors = fieldErrors(signIn.error);
  return (
    <div className="page">
      <title>Sign in · Swapan Bhowmik</title>
      <meta name="robots" content="noindex" />
      <h1>Sign in</h1>
      <form onSubmit={submit} noValidate>
        <Field label="Username" name="username" autoComplete="username" required error={errors.username} />
        <Field
          label="Password"
          name="password"
          type="password"
          autoComplete="current-password"
          required
          error={errors.password}
        />
        <FormError error={signIn.error} />
        <button type="submit" disabled={signIn.isPending}>
          {signIn.isPending ? 'Signing in…' : 'Sign in'}
        </button>
      </form>
    </div>
  );
}
