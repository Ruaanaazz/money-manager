import { useState } from 'react';
import { Upload, UserRound } from 'lucide-react';
import { api } from './api';
import { Field } from './ui';

export function Avatar({ profile }) {
  return profile?.avatar ? <img className="avatar" alt="" src={profile.avatar} /> :
    <span className="avatar avatar-placeholder" aria-hidden="true">{profile?.name?.trim().slice(0, 2).toUpperCase() || <UserRound size={17} />}</span>;
}

export default function Profile({ profile, update, notify }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  async function mutate(path, method, body, message) {
    setBusy(true);
    setError(null);
    try {
      update(await api(path, { method, body }));
      notify(message);
    } catch (failure) {
      setError(failure);
    } finally {
      setBusy(false);
    }
  }

  function save(event) {
    event.preventDefault();
    mutate('/profile', 'PUT', Object.fromEntries(new FormData(event.currentTarget)), 'Profile updated.');
  }

  function upload(event) {
    event.preventDefault();
    const body = new FormData(event.currentTarget);
    if (body.get('file').size > 1024 * 1024) {
      setError(new Error('Choose an image under 1 MB.'));
      return;
    }
    mutate('/profile/avatar', 'POST', body, 'Profile picture updated.');
  }

  return <>
    <div className="page-head"><div><h1>Profile</h1><p>Manage your name and profile picture.</p></div></div>
    <section className="panel profile-panel">
      <div className="panel-head"><Avatar profile={profile} /><div><h2>{profile.name}</h2><p>{profile.email}</p></div></div>
      <form className="stack profile-form" onSubmit={save}>
        <Field label="Full name" name="name" defaultValue={profile.name} maxLength={100} required errors={error?.fields} />
        <div><button className="button primary" disabled={busy}>Save changes</button></div>
      </form>
      <form className="stack profile-form" onSubmit={upload}>
        <Field label="Profile picture" name="file" type="file" accept="image/png,image/jpeg" required />
        <small>PNG or JPEG, up to 1 MB and 2048 × 2048 pixels.</small>
        <div><button className="button" disabled={busy}><Upload size={16} /> Upload photo</button></div>
      </form>
      {error && <div className="alert profile-error" role="alert">{error.message}</div>}
    </section>
  </>;
}
