import { useState } from 'react';
import { ArrowDownLeft, ArrowRight, ArrowUpRight, Banknote, ChartNoAxesCombined, Wallet } from 'lucide-react';
import { Link } from 'react-router-dom';
import {
  CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';
import { money, query, today } from './api';
import { Data, Empty, EntriesTable, useData } from './ui';

const monthLabel = (value) => new Date(value + '-01T00:00:00').toLocaleDateString('en', { month: 'short' });
const longMonth = (value) => new Date(value + '-01T00:00:00').toLocaleDateString('en', { month: 'long', year: 'numeric' });

function delta(current, previous, rate) {
  if (current == null || previous == null || (!rate && Number(previous) === 0)) return '—';
  const diff = rate ? current - previous : (current - previous) / Math.abs(previous) * 100;
  return (diff > 0 ? '+' : '') + diff.toFixed(1) + (rate ? ' pp' : '%');
}

function Metrics({ data }) {
  const metrics = [
    ['Total balance', money(data.balance), Wallet, 'All recorded transactions'],
    ['Monthly income', money(data.current.income), ArrowDownLeft, delta(data.current.income, data.previous.income)],
    ['Monthly expenses', money(data.current.expense), ArrowUpRight, delta(data.current.expense, data.previous.expense)],
    ['Net savings rate', data.current.savingsRate == null ? '—' : data.current.savingsRate + '%',
      ChartNoAxesCombined, delta(data.current.savingsRate, data.previous.savingsRate, true)],
  ];
  return <div className="metrics">{metrics.map(([label, value, Icon, change], index) =>
    <article className="metric" key={label}>
      <div className="metric-label">{label}<Icon size={18} strokeWidth={1.65} /></div>
      <strong>{value}</strong>
      <div className="metric-foot">{index ? <><span className="delta">{change}</span> vs previous month</> : change}</div>
    </article>)}</div>;
}

function TrendTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return <div className="chart-tooltip"><strong>{longMonth(label)}</strong>{payload.map((value) =>
    <div key={value.name}><span>{value.name}</span><b>{money(value.value)}</b></div>)}</div>;
}

export default function Overview({ revision, add }) {
  const [month, setMonth] = useState(today().slice(0, 7));
  const state = useData('/dashboard' + query({ month }), revision);
  const notes = useData('/notifications', revision);
  return <>
    <div className="page-head"><div><h1>Overview</h1><p>Track your balance, income and spending.</p></div>
      <label className="month"><span className="sr-only">Reporting month</span><input type="month" value={month}
        onChange={(event) => setMonth(event.target.value || today().slice(0, 7))} /></label></div>
    {notes.data?.length > 0 && <div className="notice"><Banknote size={17} />{notes.data[0]}</div>}
    <Data state={state}>{(data) => <>
      <Metrics data={data} />
      <div className="overview-grid">
        <section className="panel"><div className="panel-head"><div><h2>Cash flow</h2><p>Income and expenses over six months</p></div></div>
          {data.trend.every((item) => !item.expense && !item.income) ?
            <Empty title="No cash flow for this period" icon={ChartNoAxesCombined}><p>Add a transaction to start the chart.</p></Empty> :
            <div className="chart" aria-label="Six-month income and expense chart">
              <ResponsiveContainer width="100%" height="100%">
                <LineChart data={data.trend} margin={{ top: 14, right: 12, bottom: 4, left: 2 }}>
                  <CartesianGrid vertical={false} stroke="#e7ebe7" strokeDasharray="3 4" />
                  <XAxis dataKey="month" tickFormatter={monthLabel} axisLine={false} tickLine={false} />
                  <YAxis width={58} axisLine={false} tickLine={false} tickFormatter={(n) => Intl.NumberFormat('en', { notation: 'compact' }).format(n)} />
                  <Tooltip content={<TrendTooltip />} />
                  <Legend iconType="circle" iconSize={8} />
                  <Line type="monotone" dataKey="income" name="Income" stroke="#28664f" strokeWidth={2} dot={false} isAnimationActive={false} />
                  <Line type="monotone" dataKey="expense" name="Expenses" stroke="#b36b70" strokeWidth={2} dot={false} isAnimationActive={false} />
                </LineChart>
              </ResponsiveContainer>
            </div>}
        </section>
        <section className="panel"><div className="panel-head"><div><h2>Spending breakdown</h2><p>{longMonth(month)}</p></div></div>
          {data.breakdown.length ? <ul className="breakdown">{data.breakdown.map(({ name, amount }) =>
            <li key={name}><div><span>{name}</span><strong>{money(amount)}</strong></div>
              <progress max={Number(data.current.expense)} value={Number(amount)} aria-label={name} /></li>)}</ul> :
            <Empty title="No expenses this month"><p>Your expense categories will appear here.</p></Empty>}
        </section>
      </div>
      <section className="panel recent"><div className="panel-head"><div><h2>Recent transactions</h2><p>Your latest activity across all categories</p></div>
        <Link to="/transactions" className="text-button view-all">View all <ArrowRight size={15} /></Link></div>
        {data.recent.length ? <EntriesTable items={data.recent} /> :
          <Empty title="No transactions yet"><p>Add your first income or expense.</p><button className="button" onClick={add}>Add transaction</button></Empty>}
      </section>
    </>}</Data>
  </>;
}
