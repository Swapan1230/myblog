import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { FormEvent } from 'react';
import { api, fieldErrors } from '../api/client';
import { queries } from '../api/queries';
import type { PageName } from '../api/types';
import { Field } from '../components/Field';
import { FormError } from '../components/FormError';
import { QueryState } from '../components/QueryState';

export function PagesAdmin() {
  return (
    <>
      <h1>Pages</h1>
      <PageForm name="home" label="Home introduction" rows={4} />
      <PageForm name="about" label="About page" rows={14} />
    </>
  );
}

function PageForm({ name, label, rows }: { name: PageName; label: string; rows: number }) {
  const client = useQueryClient();
  const save = useMutation({
    mutationFn: (body: FormDataEntryValue | null) => api(`/content/admin/pages/${name}`, 'PUT', { body }),
    onSuccess: () => client.invalidateQueries({ queryKey: queries.page(name).queryKey }),
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    save.mutate(new FormData(event.currentTarget).get('body'));
  }

  return (
    <QueryState query={useQuery(queries.page(name))}>
      {(page) => (
        <form onSubmit={submit} noValidate>
          <Field
            label={label}
            hint="Markdown works here."
            name="body"
            multiline
            rows={rows}
            defaultValue={page.body}
            error={fieldErrors(save.error).body}
          />
          <FormError error={save.error} />
          <div className="actions">
            <button type="submit" disabled={save.isPending}>
              {`Save ${label.toLowerCase()}`}
            </button>
            <span role="status">{save.isPending ? 'Saving…' : save.isSuccess ? 'Saved.' : ''}</span>
          </div>
        </form>
      )}
    </QueryState>
  );
}
