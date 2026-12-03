import { useEffect, useState } from 'react';
import { ArrowRight, Check, Landmark, MailCheck } from 'lucide-react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from './api';
import { Field } from './ui';

export function Brand() {
  return <span className="brand"><span className="brand-mark"><Landmark size={20} strokeWidth={1.7} /></span>Money Manager</span>;
}

export default function Auth({ mode, signIn, loadOverview }) {
  const navigate = useNavigate();
  const register = mode === 'register';
  const activate = mode === 'activate';
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [result, setResult] = useState(null);
  const [token] = useState(() => new URLSearchParams(window.location.hash.slice(1)).get('token'));
  const [slow, setSlow] = useState(false);

  useEffect(() => {
    if (!loadOverview) return;
    const controller = new AbortController();
    api('/actuator/health', { guest: true, signal: controller.signal }).catch(() => {});
    loadOverview().catch(() => {});
    return () => controller.abort();
  }, [loadOverview]);

  useEffect(() => {
    if (!busy) return;
    const timer = setTimeout(() => setSlow(true), 4000);
    return () => clearTimeout(timer);
  }, [busy]);

  async function submit(event) {
    event.preventDefault();
    setSlow(false);
    setBusy(true);
    setError(null);
    const fields = Object.fromEntries(new FormData(event.currentTarget));
    const body = activate ? { ...fields, token } : fields;
    try {
      const data = await api('/auth/' + mode, { method: 'POST', body, guest: true });
      if (activate) {
        setResult({ activated: true });
        window.history.replaceState(null, '', '/activate');
      } else if (register) {
        setResult(data);
      } else {
        signIn(data);
        navigate('/overview', { replace: true });
      }
    } catch (failure) {
      setError(failure);
    } finally {
      setBusy(false);
    }
  }
  const title = activate ? 'Activate your account' : register ? 'Create your account' : 'Welcome back';
  return <main className="auth">
    <aside className="auth-side">
      <Brand />
      <div className="auth-art" aria-hidden="true">
        <div className="auth-art-rings" />
        <div className="auth-art-card"><Landmark size={41} strokeWidth={1.05} /><span>PERSONAL FINANCE</span><strong>Money Manager</strong></div>
      </div>
    </aside>
    <section className="auth-main"><div className="auth-card">
      <div className="auth-mobile-brand"><Brand /></div>
      {result ? <>
        <span className="empty-icon">{result.activated ? <Check /> : <MailCheck />}</span>
        <h1>{result.activated ? 'Account activated' : 'Check your inbox'}</h1>
        <p>{result.activated ? 'You can now sign in to your account.' :
          result.activationUrl ? 'Email is disabled in this preview. Use the activation link below.' : 'Open the activation link sent to your email address.'}</p>
        <Link className="button primary wide" to={result.activationUrl ? new URL(result.activationUrl).pathname + new URL(result.activationUrl).hash : '/login'}>
          {result.activationUrl ? 'Open activation link' : 'Go to sign in'} <ArrowRight size={17} />
        </Link>
      </> : <>
        <h1>{title}</h1>
        <p>{activate ? 'Enter the password you used to register to activate this email address.' :
          register ? 'Enter your details to start tracking your finances.' : 'Sign in to your personal finance workspace.'}</p>
        <form onSubmit={submit} className="stack">
          {register && <Field label="Full name" name="name" autoComplete="name" maxLength={100} required errors={error?.fields} />}
          {!activate && <>
            <Field label="Email address" name="email" type="email" autoComplete="email" maxLength={254} required errors={error?.fields} />
            <Field label="Password" name="password" type="password" autoComplete={register ? 'new-password' : 'current-password'}
              minLength={register ? 10 : undefined} maxLength={72} required errors={error?.fields} />
            {register && <small>Use at least 10 characters.</small>}
          </>}
          {activate && token && <Field label="Registration password" name="password" type="password"
            autoComplete="current-password" maxLength={72} required errors={error?.fields} />}
          {activate && !token && <div className="alert" role="alert">This activation link is missing its token.</div>}
          {error && <div className="alert" role="alert">{error.message}</div>}
          <button className="button primary wide" disabled={busy || (activate && !token)}>
            {busy ? (loadOverview ? 'Signing in…' : 'Please wait…') : activate ? 'Activate account' : register ? 'Create account' : 'Sign in'} <ArrowRight size={17} />
          </button>
          {busy && slow && loadOverview && <small role="status">
            The server may be waking up after being idle. Keep this page open while sign-in finishes.
          </small>}
        </form>
        <p className="auth-switch">{activate ? <Link to="/register">Request an activation link</Link> : register ?
          <>Already registered? <Link to="/login">Sign in</Link></> : <>New to Money Manager? <Link to="/register">Create an account</Link></>}</p>
      </>}
    </div></section>
  </main>;
}
