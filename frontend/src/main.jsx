import { lazy, Suspense, useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Link, Navigate, NavLink, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { ArrowLeftRight, Bell, ChevronDown, CircleCheck, FolderOpen, LayoutDashboard, LogOut, Menu, Plus, UserRound, X } from 'lucide-react';
import Auth, { Brand } from './Auth';
import Landing from './Landing';
import { Categories, Transactions } from './Ledger';
import Profile, { Avatar } from './Profile';
import { Editor } from './Editors';
import { Data, Drawer, Empty, Loading, useData } from './ui';
import { getToken, setToken } from './api';
import '@fontsource-variable/inter';
import './styles.css';

const loadOverview = () => import('./Overview');
const Overview = lazy(loadOverview);

const navigation = [
  ['/overview', 'Overview', LayoutDashboard],
  ['/transactions', 'Transactions', ArrowLeftRight],
  ['/categories', 'Categories', FolderOpen],
];

function Notifications({ revision, close }) {
  const state = useData('/notifications', revision);
  return <Drawer title="Notifications" close={close}><Data state={state}>{(items) => items.length ?
    <ul className="notifications">{items.map((item) => <li key={item}>{item}</li>)}</ul> :
    <Empty title="You’re all caught up"><p>New account notices will appear here.</p></Empty>}</Data></Drawer>;
}

function Workspace({ signOut, profile, update }) {
  const location = useLocation();
  const [mobile, setMobile] = useState(false);
  const [drawer, setDrawer] = useState(null);
  const [revision, setRevision] = useState(0);
  const [toast, setToast] = useState(null);
  const add = () => setDrawer({ type: 'transaction' });
  const close = () => setDrawer(null);
  const notify = (text, error = false) => setToast({ text, error });

  useEffect(() => {
    if (!toast) return;
    const timer = setTimeout(() => setToast(null), 5500);
    return () => clearTimeout(timer);
  }, [toast]);

  const links = (closeMenu) => navigation.map(([path, label, Icon]) =>
    <NavLink to={path} key={path} onClick={closeMenu}><Icon size={18} strokeWidth={1.7} />{label}</NavLink>);
  const active = navigation.find(([path]) => path === location.pathname)?.[1] || 'Profile';
  return <div className="workspace">
    <a className="skip" href="#main-content">Skip to content</a>
    <aside className="sidebar">
      <Link className="brand-link" to="/overview"><Brand /></Link>
      <nav aria-label="Main navigation">{links()}</nav>
      <Link className="sidebar-profile" to="/profile"><Avatar profile={profile} /><span><strong>{profile.name}</strong><small>Personal workspace</small></span></Link>
    </aside>
    {mobile && <Drawer title="Navigation" close={() => setMobile(false)}><nav className="mobile-links" aria-label="Main navigation">{links(() => setMobile(false))}</nav></Drawer>}
    <div className="workspace-body">
      <header className="topbar">
        <div className="breadcrumb"><button className="icon-button mobile-nav" aria-label="Open navigation" onClick={() => setMobile(true)}><Menu size={21} /></button>
          <span>Workspace</span><span className="slash">/</span><strong>{active}</strong></div>
        <div className="actions">
          <button className="button primary add-button" onClick={add}><Plus size={17} /><span>Add transaction</span></button>
          <button className="icon-button" aria-label="Notifications" onClick={() => setDrawer({ type: 'notifications' })}><Bell size={19} /></button>
          <details className="account-menu"><summary aria-label="Account menu"><Avatar profile={profile} /><ChevronDown size={14} /></summary>
            <div className="menu-popover"><Link to="/profile" onClick={(event) => { event.currentTarget.closest('details').open = false; }}><UserRound size={16} /> Profile</Link>
              <button onClick={signOut}><LogOut size={16} /> Sign out</button></div></details>
        </div>
      </header>
      <main id="main-content" className="content" tabIndex={-1}>
        <Routes>
          <Route path="/overview" element={<Suspense fallback={<Loading />}><Overview revision={revision} add={add} /></Suspense>} />
          <Route path="/transactions" element={<Transactions revision={revision} add={add} notify={notify}
            edit={(item) => setDrawer({ type: 'transaction', item })} />} />
          <Route path="/categories" element={<Categories revision={revision} add={() => setDrawer({ type: 'category' })}
            edit={(item) => setDrawer({ type: 'category', item })} />} />
          <Route path="/profile" element={<Profile profile={profile} update={update} notify={notify} />} />
          <Route path="*" element={<Navigate replace to="/overview" />} />
        </Routes>
      </main>
    </div>
    {drawer?.type === 'notifications' ? <Notifications revision={revision} close={close} /> : drawer &&
      <Editor {...drawer} close={close} saved={(message) => { close(); setRevision((value) => value + 1); notify(message); }} />}
    {toast && <div className={'toast ' + (toast.error ? 'toast-error' : '')} role={toast.error ? 'alert' : 'status'}>
      {!toast.error && <CircleCheck size={19} />}{toast.text}<button className="icon-button" aria-label="Dismiss notification"
        onClick={() => setToast(null)}><X size={16} /></button></div>}
  </div>;
}

function Restore({ setProfile }) {
  const state = useData('/profile');
  useEffect(() => { if (state.data) setProfile(state.data); }, [state.data, setProfile]);
  return <main className="restore"><Data state={state}>{() => null}</Data></main>;
}

function App() {
  const navigate = useNavigate();
  const [token, session] = useState(getToken);
  const [profile, setProfile] = useState(null);
  function signIn(data) { setToken(data.token); session(data.token); setProfile(data.profile); }
  useEffect(() => {
    function expire() {
      session(null);
      setProfile(null);
      navigate('/login', { replace: true });
    }
    window.addEventListener('session-expired', expire);
    return () => window.removeEventListener('session-expired', expire);
  }, [navigate]);

  function signOut() {
    setToken(null);
    session(null);
    setProfile(null);
    navigate('/login', { replace: true });
  }
  return <Routes>
    <Route path="/" element={<Landing />} />
    <Route path="/activate" element={<Auth key="activate" mode="activate" />} />
    <Route path="/login" element={token ? <Navigate replace to="/overview" /> : <Auth key="login" mode="login" signIn={signIn} loadOverview={loadOverview} />} />
    <Route path="/register" element={token ? <Navigate replace to="/overview" /> : <Auth key="register" mode="register" />} />
    <Route path="*" element={!token ? <Navigate replace to="/login" /> : profile ?
      <Workspace signOut={signOut} profile={profile} update={setProfile} /> : <Restore setProfile={setProfile} />} />
  </Routes>;
}

createRoot(document.getElementById('root')).render(<BrowserRouter><App /></BrowserRouter>);
