import { cloneElement, useEffect, useId, useRef, useState } from 'react';
import { ArrowDownLeft, ArrowUpRight, CircleAlert, Inbox, X } from 'lucide-react';
import { api, dateLabel, money } from './api';

export function useData(path, revision = 0) {
  const [state, setState] = useState({ loading: true });
  const [attempt, retry] = useState(0);
  useEffect(() => {
    if (!path) return;
    const controller = new AbortController();
    setState({ loading: true });
    api(path, { signal: controller.signal })
      .then((data) => { if (!controller.signal.aborted) setState({ data }); })
      .catch((error) => {
        if (!controller.signal.aborted) setState({ error: error.message });
      });
    return () => controller.abort();
  }, [path, revision, attempt]);
  return { ...state, retry: () => retry((value) => value + 1) };
}

export function Loading() {
  return <div className="skeletons" role="status" aria-label="Loading">
    <i /><i /><i /><i />
  </div>;
}

export function Empty({ title, children, icon: Icon = Inbox }) {
  return <div className="empty"><span className="empty-icon"><Icon size={21} /></span>
    <strong>{title}</strong><div>{children}</div></div>;
}

export function Failure({ error, retry }) {
  return <Empty title="Couldn’t load this view" icon={CircleAlert}>
    <p>{error}</p><button className="button" onClick={retry}>Try again</button>
  </Empty>;
}

export function Data({ state, children }) {
  if (state.loading) return <Loading />;
  if (state.error) return <Failure {...state} />;
  return children(state.data);
}

export function Field({ label, name, errors, children, hint, ...props }) {
  const error = errors?.[name];
  const id = useId();
  const control = {
    id, name, 'aria-invalid': Boolean(error), 'aria-describedby': [hint && id + '-hint', error && id + '-error'].filter(Boolean).join(' ') || undefined,
  };
  return <div className="field">
    <label htmlFor={id}>{label}</label>
    {children ? cloneElement(children, control) : <input {...control} {...props} />}
    {hint && <small id={id + '-hint'}>{hint}</small>}
    {error && <small className="field-error" id={id + '-error'}>{error}</small>}
  </div>;
}

export function Drawer({ title, close, children }) {
  const ref = useRef();
  useEffect(() => {
    const dialog = ref.current;
    dialog.showModal();
    return () => dialog.close();
  }, []);
  return <dialog className="drawer" ref={ref} aria-labelledby="drawer-title" onCancel={(event) => {
    event.preventDefault();
    close();
  }}>
    <div className="drawer-head"><h2 id="drawer-title">{title}</h2><button className="icon-button" aria-label="Close drawer" onClick={close}><X size={20} /></button></div>
    <div className="drawer-body">{children}</div>
  </dialog>;
}

export function KindBadge({ kind }) {
  const income = kind === 'INCOME';
  const Icon = income ? ArrowDownLeft : ArrowUpRight;
  return <span className={'kind ' + (income ? 'income' : 'expense')}><Icon size={13} />{income ? 'Income' : 'Expense'}</span>;
}

export function EntriesTable({ items, edit, sort, order }) {
  const header = (label, name) => <th scope="col" aria-sort={order?.sort === name ?
    (order.direction === 'asc' ? 'ascending' : 'descending') : undefined}>
    {sort ? <button className="sort" onClick={() => sort(name)}>{label}{order.sort === name ? (order.direction === 'asc' ? ' ↑' : ' ↓') : ''}</button> : label}
  </th>;
  return <div className="table-scroll"><table>
    <thead><tr>{header('Transaction', 'title')}<th scope="col">Category</th>{header('Date', 'date')}{header('Amount', 'amount')}{edit && <th scope="col"><span className="sr-only">Actions</span></th>}</tr></thead>
    <tbody>{items.map((item) => <tr key={item.id}>
      <td><div className="table-title">{item.title}</div><KindBadge kind={item.kind} /></td>
      <td>{item.category.name}</td><td>{dateLabel(item.date)}</td>
      <td className={'amount ' + (item.kind === 'INCOME' ? 'positive' : '')}>{item.kind === 'INCOME' ? '+' : '−'}{money(item.amount)}</td>
      {edit && <td><button className="text-button" aria-label={'Edit ' + item.title} onClick={() => edit(item)}>Edit</button></td>}
    </tr>)}</tbody>
  </table></div>;
}
