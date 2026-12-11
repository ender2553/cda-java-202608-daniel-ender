import { useState } from 'react';
import SubmitTransaction from './components/SubmitTransaction';
import DecisionsTable from './components/DecisionsTable';
import RulesPanel from './components/RulesPanel';
import './App.css';

export function App() {
  // Incremented after each successful submit to refresh the decisions table.
  const [refreshToken, setRefreshToken] = useState(0);

  return (
    <div className="app">
      <header className="app-header">
        <h1>Validation Console</h1>
        <p className="subtitle">HarborFT — Transaction Validation Service</p>
      </header>

      <main className="layout">
        <SubmitTransaction
          onValidated={() => setRefreshToken((token) => token + 1)}
        />
        <DecisionsTable refreshToken={refreshToken} />
        <RulesPanel />
      </main>
    </div>
  );
}

export default App;
