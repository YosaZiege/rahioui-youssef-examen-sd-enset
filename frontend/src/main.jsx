import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './style.css';

const money = new Intl.NumberFormat('fr-MA', { style: 'currency', currency: 'MAD' });
const demoRib = '000000000000000000000010';

async function request(path, body) {
  const res = await fetch(`/api${path}`, body === undefined ? undefined : {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body),
  });
  const data = await res.json().catch(() => null);
  if (!res.ok || data === null) throw new Error(data?.detail || data?.message || `Erreur HTTP ${res.status}`);
  return data;
}

async function awaitProjection(path, id, status) {
  for (let attempt = 0; attempt < 10; attempt++) {
    const list = await request(path);
    if (list.some(row => row.id === id && (!status || row.status === status))) return list;
    await new Promise(resolve => setTimeout(resolve, 300));
  }
  throw new Error('Commande acceptée. La mise à jour tarde ; cliquez sur Actualiser.');
}

function App() {
  const [beneficiaries, setBeneficiaries] = useState([]);
  const [transfers, setTransfers] = useState([]);
  const [message, setMessage] = useState('');
  const [reply, setReply] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function action(work) {
    setBusy(true);
    setError('');
    try { await work(); }
    catch (failure) { setError(failure.message); }
    finally { setBusy(false); }
  }

  function refresh() {
    return action(() => Promise.all([
      request('/beneficiaries').then(setBeneficiaries),
      request('/transfers').then(setTransfers),
    ]));
  }

  useEffect(() => { refresh(); }, []);

  function submitBeneficiary(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const data = Object.fromEntries(new FormData(form));
    action(async () => {
      const { id } = await request('/beneficiaries', data);
      form.reset();
      setBeneficiaries(await awaitProjection('/beneficiaries', id));
    });
  }

  function submitTransfer(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const data = Object.fromEntries(new FormData(form));
    action(async () => {
      const { id } = await request('/transfers', { ...data, amount: Number(data.amount) });
      form.reset();
      setTransfers(await awaitProjection('/transfers', id, 'PENDING'));
    });
  }

  function changeTransfer(id, status) {
    action(async () => {
      await request(`/transfers/${id}/status`, { status });
      setTransfers(await awaitProjection('/transfers', id, status));
    });
  }

  function ask(event) {
    event.preventDefault();
    setReply(null);
    action(async () => setReply(await request('/chat', { message: message.trim() })));
  }

  return (
    <main>
      <header>
        <div><h1>POC bancaire</h1><p>Bénéficiaires, virements et assistant MCP</p></div>
        <button type="button" className="secondary" onClick={refresh} disabled={busy}>Actualiser</button>
      </header>
      {error && <p className="error" role="alert">{error}</p>}

      <section>
        <h2>Bénéficiaires</h2>
        <form className="fields" onSubmit={submitBeneficiary}>
          <label>Nom<input name="lastName" required /></label>
          <label>Prénom<input name="firstName" required /></label>
          <label>RIB<input name="rib" inputMode="numeric" pattern="[0-9]{24}" placeholder="24 chiffres" required /></label>
          <label>Type<select name="personType"><option value="PHYSIQUE">Physique</option><option value="MORALE">Morale</option></select></label>
          <button disabled={busy}>Ajouter</button>
        </form>
        {beneficiaries.length ? <ul className="records">
          {beneficiaries.map(b => <li key={b.id}><strong>{b.firstName} {b.lastName}</strong><small>{b.personType}</small></li>)}
        </ul> : <p className="muted">Aucun bénéficiaire.</p>}
      </section>

      <section>
        <h2>Virements</h2>
        <form className="fields" onSubmit={submitTransfer}>
          <label>Bénéficiaire<select name="beneficiaryId" required defaultValue="">
            <option value="" disabled>Choisir…</option>
            {beneficiaries.map(b => <option key={b.id} value={b.id}>{b.firstName} {b.lastName}</option>)}
          </select></label>
          <label>RIB débité<input name="sourceRib" inputMode="numeric" pattern="[0-9]{24}" defaultValue={demoRib} required /></label>
          <label>Montant (DH)<input name="amount" type="number" min="100.01" step="0.01" required /></label>
          <label>Type<select name="type"><option value="NORMAL">Normal</option><option value="INSTANTANE">Instantané</option></select></label>
          <label>Description<input name="description" maxLength={255} /></label>
          <button disabled={busy || !beneficiaries.length}>Créer le virement</button>
        </form>
        {transfers.length ? <ul className="records">
          {transfers.map(t => <li key={t.id}>
            <div><strong>{money.format(t.amount)}{t.description && ` · ${t.description}`}</strong><small>{t.id}</small></div>
            <div className="actions">
              <span className={`badge ${t.status.toLowerCase()}`}>{t.status}</span>
              {t.status === 'PENDING' && <button type="button" className="secondary" disabled={busy} onClick={() => changeTransfer(t.id, 'EXECUTED')}>Exécuter</button>}
              <button type="button" className="secondary" disabled={busy} onClick={() => {
                setMessage(`Quel est le statut du virement ${t.id} ?`);
                document.getElementById('chat-message').focus();
              }}>Demander à l’assistant</button>
            </div>
          </li>)}
        </ul> : <p className="muted">Aucun virement.</p>}
      </section>

      <section>
        <h2>Assistant</h2>
        <form className="chat" onSubmit={ask}>
          <label>Question<input id="chat-message" value={message} onChange={e => setMessage(e.target.value)} maxLength={1000} required placeholder="Quel est le statut du virement … ?" /></label>
          <button disabled={busy || !message.trim()}>Envoyer</button>
        </form>
        {reply && <p className="answer" role="status">{reply.answer} <small>{reply.mode}</small></p>}
      </section>
    </main>
  );
}

createRoot(document.getElementById('root')).render(<App />);
