import { ArrowRight, ArrowUpRight, Wallet } from 'lucide-react';
import { Link } from 'react-router-dom';
import { Brand } from './Auth';
import { getToken, money } from './api';

const sample = [28, 42, 63, 51, 78, 96];
const months = ['Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

export default function Landing() {
  return <main className="landing">
    <header className="landing-bar"><Brand /><Link className="button" to={getToken() ? "/overview" : "/login"}>{getToken() ? "Open workspace" : "Sign in"} <ArrowUpRight size={16} /></Link></header>
    <section className="landing-hero">
      <div className="landing-intro">
        <h1>A clearer view of your money.</h1>
        <p>Track what comes in, see where it goes, and keep your income, expenses and savings in one place.</p>
        <Link className="button primary" to="/register">Create an account <ArrowRight size={17} /></Link>
      </div>
      <section className="landing-sample" aria-label="Example Money Manager dashboard">
        <div className="sample-top"><span className="empty-icon"><Wallet size={20} /></span><span>Sample dashboard</span></div>
        <p>Total balance</p><strong>{money(48750)}</strong>
        <div className="sample-series" aria-hidden="true">{sample.map((height, index) =>
          <div key={months[index]}><i style={{ height: height + '%' }} /><span>{months[index]}</span></div>)}</div>
      </section>
    </section>
    {import.meta.env.VITE_CLOUD_PREVIEW === 'true' && <footer className="preview-footer">
      <p>This preview uses temporary data and activation links in the browser.</p>
      <a href="/money-manager.zip" download>Download project ZIP and deployment guide</a>
    </footer>}
  </main>;
}
