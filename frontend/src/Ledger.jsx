import { useState } from 'react';
import { Download, FolderOpen, Mail, Plus, Search } from 'lucide-react';
import { Link } from 'react-router-dom';
import { api, query } from './api';
import { Data, Empty, EntriesTable, KindBadge, useData } from './ui';

export function Transactions({ revision, edit, add, notify }) {
  const [filters, setFilters] = useState({ search: '', kind: '', categoryId: '', from: '', to: '' });
  const [order, setOrder] = useState({ sort: 'date', direction: 'desc' });
  const [page, setPage] = useState(0);
  const [exporting, setExporting] = useState(false);
  const categories = useData('/categories', revision);
  const state = useData('/transactions' + query({ ...filters, ...order, page }), revision);

  function change(event) {
    const { name, value } = event.target;
    setFilters((current) => ({ ...current, [name]: value, ...(name === 'kind' ? { categoryId: '' } : {}) }));
    setPage(0);
  }

  function sort(name) {
    setPage(0);
    setOrder({ sort: name, direction: order.sort === name && order.direction === 'asc' ? 'desc' : 'asc' });
  }

  async function exportFile(email) {
    setExporting(true);
    const suffix = query(filters);
    try {
      if (email) {
        await api('/transactions/export/email' + suffix, { method: 'POST' });
        notify('Spreadsheet sent to your account email.');
      } else {
        const blob = await api('/transactions/export' + suffix, { binary: true });
        const url = URL.createObjectURL(blob);
        const anchor = document.createElement('a');
        anchor.href = url;
        anchor.download = 'transactions.xlsx';
        document.body.append(anchor);
        anchor.click();
        anchor.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
        notify('Spreadsheet downloaded.');
      }
    } catch (error) {
      notify(error.message, true);
    } finally {
      setExporting(false);
    }
  }

  return <>
    <div className="page-head"><div><h1>Transactions</h1><p>Find and manage your income and expenses.</p></div>
      <div className="actions"><button className="button" disabled={exporting} onClick={() => exportFile(false)}><Download size={16} /> Export Excel</button>
        <button className="button" disabled={exporting} onClick={() => exportFile(true)}><Mail size={16} /> Email Excel</button></div></div>
    <section className="panel">
      <div className="filters">
        <label className="search"><Search size={17} /><span className="sr-only">Search transactions</span>
          <input name="search" placeholder="Search transactions" value={filters.search} maxLength={120} onChange={change} /></label>
        <label><span className="sr-only">Transaction type</span><select name="kind" value={filters.kind} onChange={change}>
          <option value="">All types</option><option value="INCOME">Income</option><option value="EXPENSE">Expense</option>
        </select></label>
        <label><span className="sr-only">Category</span><select name="categoryId" value={filters.categoryId} onChange={change} disabled={!categories.data}>
          <option value="">All categories</option>{categories.data?.filter((category) => !filters.kind || category.kind === filters.kind)
            .map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
        </select></label>
        <label className="date-filter">From<input type="date" name="from" value={filters.from} onChange={change} /></label>
        <label className="date-filter">To<input type="date" name="to" value={filters.to} onChange={change} /></label>
      </div>
      {categories.error && <p className="inline-notice">Category filter unavailable. <button className="text-button" onClick={categories.retry}>Retry</button></p>}
      <Data state={state}>{(data) => <>
        {data.items.length ? <EntriesTable items={data.items} edit={edit} sort={sort} order={order} /> :
          <Empty title={Object.values(filters).some(Boolean) ? 'No matching transactions' : 'No transactions yet'}>
            <p>{Object.values(filters).some(Boolean) ? 'Try a different search or date range.' : 'Add an income or expense to start your ledger.'}</p>
            <button className="button" onClick={add}>Add transaction</button>
          </Empty>}
        {data.total > 0 || page > 0 ? <div className="pagination"><span>{data.total} transactions</span>
          <div className="actions"><button className="button" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
            <span>Page {page + 1}</span>
            <button className="button" disabled={page + 1 >= data.pages} onClick={() => setPage(page + 1)}>Next</button></div></div> : null}
      </>}</Data>
    </section>
  </>;
}

export function Categories({ revision, edit, add }) {
  const state = useData('/categories', revision);
  return <>
    <div className="page-head"><div><h1>Categories</h1><p>Organize transactions into groups that make sense to you.</p></div>
      <button className="button primary" onClick={add}><Plus size={17} /> Add category</button></div>
    <section className="panel"><Data state={state}>{(items) => items.length ?
      <ul className="category-list">{items.map((item) => <li key={item.id}>
        <span className="category-icon"><FolderOpen size={18} /></span><strong>{item.name}</strong>
        <KindBadge kind={item.kind} /><button className="text-button" aria-label={'Edit ' + item.name} onClick={() => edit(item)}>Edit</button>
      </li>)}</ul> :
      <Empty title="No categories yet" icon={FolderOpen}><p>Create an income or expense category first.</p>
        <button className="button" onClick={add}>Add category</button></Empty>}</Data></section>
    <p className="subtle-link"><Link to="/transactions">View transactions</Link></p>
  </>;
}
