import React from 'react';
import { createRoot } from 'react-dom/client';

function App() {
  return (
    <main>
      <h1>POC bancaire</h1>
      <h2>Bénéficiaires</h2>
      <h2>Virements</h2>
      <h2>Assistant</h2>
    </main>
  );
}

createRoot(document.getElementById('root')).render(<App />);
