import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api, currencyCode, today } from './api';
import { Data, Drawer, Field, useData } from './ui';

export function Editor({ type, item, close, saved }) {
  const category = type === 'category';
  const name = category ? 'category' : 'transaction';
  const endpoint = category ? '/categories' : '/transactions';
  const [kind, setKind] = useState(item?.kind || 'EXPENSE');
  const [categoryId, setCategoryId] = useState(item?.category?.id || '');
  const [busy, setBusy] = useState(false);
  const [confirm, setConfirm] = useState(false);
  const [error, setError] = useState(null);
  const categories = useData(category ? null : '/categories');
  const matching = categories.data?.filter((value) => value.kind === kind) || [];

  async function submit(event) {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(event.currentTarget));
    await mutate(item ? 'PUT' : 'POST', body);
  }

  async function mutate(method, body) {
    setError(null);
    setBusy(true);
    try {
      await api(endpoint + (item ? '/' + item.id : ''), { method, body });
      saved((category ? 'Category' : 'Transaction') + (method === 'DELETE' ? ' deleted.' : ' saved.'));
    } catch (failure) {
      setError(failure);
    } finally {
      setBusy(false);
    }
  }

  return <Drawer title={(item ? 'Edit ' : 'Add ') + name} close={close}>
    <form className="stack" onSubmit={submit}>
      <Field label={category ? 'Category name' : 'Description'} name={category ? 'name' : 'title'} required
        hint={category ? 'A group for similar transactions, such as Groceries or Salary.' :
          'A short name for this entry, such as December salary or Weekly groceries.'}
        defaultValue={category ? item?.name : item?.title} maxLength={category ? 60 : 120} errors={error?.fields} />
      <Field label="Type" name="kind">
        <select name="kind" value={kind} onChange={(event) => { setKind(event.target.value); setCategoryId(''); }}>
          <option value="EXPENSE">Expense</option><option value="INCOME">Income</option>
        </select>
      </Field>
      {!category && <>
        <Data state={categories}>{() => <>
          <Field label="Category" name="categoryId" errors={error?.fields}
            hint="The group this entry belongs to. The list shows categories for the selected type.">
          <select name="categoryId" required value={categoryId} onChange={(event) => setCategoryId(event.target.value)}>
            <option value="">Choose a category</option>{matching.map((value) => <option key={value.id} value={value.id}>{value.name}</option>)}
          </select>
          </Field>
          {!matching.length && <small><Link to="/categories" onClick={close}>Create a category</Link> for this type first.</small>}
        </>}</Data>
        <Field label={'Amount (' + currencyCode + ')'} name="amount" type="number" min="0.01" max="9999999999999.99" step="0.01"
          defaultValue={item?.amount} required errors={error?.fields} />
        <Field label="Date" name="date" type="date" defaultValue={item?.date || today()} required errors={error?.fields} />
        <Field label="Note (optional)" name="note" errors={error?.fields}>
          <textarea name="note" maxLength={500} defaultValue={item?.note} rows={3} />
        </Field>
      </>}
      {error && <div className="alert" role="alert">{error.message}</div>}
      <div className="actions editor-buttons"><button className="button primary" disabled={busy || (!category && !matching.length)}>
        {busy ? 'Saving…' : 'Save ' + name}</button><button className="button" type="button" onClick={close}>Cancel</button></div>
    </form>
    {item && <div className="delete-area">{confirm ? <>
      <p>Delete this {name} permanently?</p>
      <div className="actions"><button className="button danger" disabled={busy} onClick={() => mutate('DELETE')}>Confirm delete</button>
        <button className="button" disabled={busy} onClick={() => setConfirm(false)}>Keep {name}</button></div>
    </> : <button className="text-button dangerous" disabled={busy} onClick={() => setConfirm(true)}>Delete {name}</button>}</div>}
  </Drawer>;
}
