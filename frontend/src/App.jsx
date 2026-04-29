import React, { useState, useEffect } from "react";
import axios from "axios";

const App = () => {
    // --- STATE ---
    const [transactions, setTransactions] = useState([]);
    const [rules, setRules] = useState("");
    const [pendingMatches, setPendingMatches] = useState([]);
    const [activeSection, setActiveSection] = useState(null); // 'import', 'mapping', 'matches'
    const [isMerged, setIsMerged] = useState(false);

    // --- INITIALISATIE ---
    useEffect(() => {
        const fetchRules = async () => {
            try {
                const response = await axios.get("http://localhost:8080/api/mapping/rules");
                setRules(response.data || "");
            } catch (err) {
                console.error("Kon regels niet ophalen", err);
            }
        };
        fetchRules();
    }, []);

    // --- HANDLERS ---
    const handleFileChange = async (e) => {
        const file = e.target.files[0];
        if (!file) return;
        const formData = new FormData();
        formData.append("file", file);

        try {
            const response = await axios.post("http://localhost:8080/api/transactions/upload", formData);
            // We pakken de transactions uit de ImportSummary wrapper
            setTransactions(response.data.transactions || []);
            setActiveSection(null);
        } catch (err) {
            alert("Upload mislukt. Controleer de backend verbinding.");
        }
    };

    // Cruciaal: deze update de state direct voor de merge-functie
    // In App.jsx
    const updateNameOnServer = async (id, newName) => {
        try {
            // Update lokale state direct voor de snelheid
            setTransactions(prev => prev.map(t => t.id === id ? { ...t, name: newName } : t));

            // Stuur naar backend zodat het daar ook "vast" staat
            await axios.patch(`http://localhost:8080/api/transactions/${id}/name`, newName, {
                headers: { 'Content-Type': 'text/plain' }
            });
        } catch (err) {
            console.error("Naam kon niet worden opgeslagen op de server", err);
        }
    };

    const deletePair = (id1, id2) => {
        setTransactions(prev => prev.filter(t => t.id !== id1 && t.id !== id2));
        setPendingMatches(prev => prev.filter(m => m.id1 !== id1));
    };

    const findMatches = () => {
        const pairs = [];
        const matchedItems = [...transactions.filter(t => t.matched)];

        while (matchedItems.length > 1) {
            const t1 = matchedItems.shift();
            const matchIdx = matchedItems.findIndex(t2 => Math.abs(t1.amount + t2.amount) < 0.01);
            if (matchIdx > -1) {
                const t2 = matchedItems.splice(matchIdx, 1)[0];
                pairs.push({ id1: t1.id, id2: t2.id, name1: t1.name, name2: t2.name, amount: Math.abs(t1.amount) });
            }
        }
        setPendingMatches(pairs);
    };

    // --- LOGICA: MERGE TO (Groepeer op actuele namen) ---
    const getDisplayTransactions = () => {
        if (!isMerged) return transactions;

        const mergedMap = transactions.reduce((acc, curr) => {
            const key = curr.name ? curr.name.trim() : "Onbekende transactie";
            if (!acc[key]) {
                acc[key] = {
                    ...curr,
                    amount: 0,
                    count: 0,
                    id: `merged-${key}`
                };
            }
            acc[key].amount += curr.amount;
            acc[key].count += 1;
            return acc;
        }, {});

        return Object.values(mergedMap);
    };

    // --- UI RENDER ---
    return (
        <div className="min-h-screen bg-slate-50 p-6 md:p-10 font-sans text-slate-900">
            <div className="max-w-5xl mx-auto">
                <header className="mb-10 text-center">
                    <h1 className="text-4xl font-extrabold text-slate-800 mb-2">Finance Dashboard</h1>
                    <p className="text-slate-500 italic">Beheer en groepeer je uitgaven</p>
                </header>

                {/* DASHBOARD NAVIGATIE */}
                <div className="grid grid-cols-2 md:grid-cols-4 gap-4 mb-8">
                    <button
                        onClick={() => setActiveSection(activeSection === 'import' ? null : 'import')}
                        className={`p-4 rounded-2xl font-bold transition-all border shadow-sm ${activeSection === 'import' ? 'bg-blue-600 text-white' : 'bg-white text-slate-600 hover:bg-slate-50'}`}
                    >
                        📂 Import
                    </button>

                    <button
                        onClick={() => { findMatches(); setActiveSection(activeSection === 'matches' ? null : 'matches'); }}
                        className={`p-4 rounded-2xl font-bold transition-all border shadow-sm ${activeSection === 'matches' ? 'bg-amber-500 text-white' : 'bg-white text-slate-600 hover:bg-slate-50'}`}
                    >
                        🔄 Tegenboekingen ({transactions.filter(t => t.matched).length})
                    </button>

                    <button
                        onClick={() => setActiveSection(activeSection === 'mapping' ? null : 'mapping')}
                        className={`p-4 rounded-2xl font-bold transition-all border shadow-sm ${activeSection === 'mapping' ? 'bg-emerald-600 text-white' : 'bg-white text-slate-600 hover:bg-slate-50'}`}
                    >
                        📝 Mapping
                    </button>

                    <button
                        onClick={() => setIsMerged(!isMerged)}
                        className={`p-4 rounded-2xl font-bold transition-all border shadow-sm ${isMerged ? 'bg-purple-600 text-white' : 'bg-white text-slate-600 hover:bg-slate-50'}`}
                    >
                        🔗 {isMerged ? 'Splits Regels' : 'Merge to'}
                    </button>
                </div>

                {/* UITKLAPBARE DETAILS SECTIES */}
                <div className="mb-8 space-y-4">
                    {activeSection === 'import' && (
                        <div className="bg-white p-6 rounded-2xl border border-blue-100 shadow-xl">
                            <h3 className="text-lg font-bold mb-4 text-blue-700">CSV Bestand Uploaden</h3>
                            <input type="file" onChange={handleFileChange} className="block w-full text-sm text-slate-500 file:mr-4 file:py-2 file:px-4 file:rounded-full file:border-0 file:bg-blue-50 file:text-blue-700 hover:file:bg-blue-100" />
                        </div>
                    )}

                    {activeSection === 'mapping' && (
                        <div className="bg-white p-6 rounded-2xl border border-emerald-100 shadow-xl">
                            <h3 className="text-lg font-bold mb-4 text-emerald-700">Categorie Mapping</h3>
                            <textarea
                                value={rules}
                                onChange={(e) => setRules(e.target.value)}
                                className="w-full h-32 p-4 bg-slate-50 border rounded-xl mb-4 font-mono text-sm"
                                placeholder="naam = Categorie"
                            />
                            <button className="bg-emerald-600 text-white px-6 py-2 rounded-xl font-bold">Bewaren</button>
                        </div>
                    )}

                    {activeSection === 'matches' && (
                        <div className="bg-white p-6 rounded-2xl border border-amber-100 shadow-xl">
                            <h3 className="text-lg font-bold mb-4 text-amber-700">Gevonden Tegenboekingen</h3>
                            {pendingMatches.length === 0 ? <p className="text-slate-400 italic">Geen matches gevonden.</p> : (
                                <div className="space-y-3">
                                    {pendingMatches.map((m, idx) => (
                                        <div key={idx} className="flex items-center justify-between p-4 bg-amber-50 rounded-xl border border-amber-100">
                                            <span className="text-sm font-medium">{m.name1} ⇄ {m.name2}</span>
                                            <div className="flex items-center gap-4">
                                                <span className="font-bold text-amber-600">€{m.amount.toFixed(2)}</span>
                                                <button onClick={() => deletePair(m.id1, m.id2)} className="bg-white text-red-500 px-3 py-1 rounded-lg font-bold border border-red-100 text-xs">WIS PAAR</button>
                                            </div>
                                        </div>
                                    ))}
                                </div>
                            )}
                        </div>
                    )}
                </div>

                {/* HOOFD TABEL */}
                <div className="bg-white rounded-3xl shadow-lg border border-slate-200 overflow-hidden">
                    <table className="w-full text-left">
                        <thead className="bg-slate-800 text-slate-100 text-[11px] uppercase tracking-widest font-bold">
                        <tr>
                            <th className="p-4">Beschrijving {isMerged && "(Gegroepeerd op Naam)"}</th>
                            <th className="p-4 text-right">Bedrag</th>
                        </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100">
                        {getDisplayTransactions().map((t) => (
                            <tr key={isMerged ? t.id : t.id} className="hover:bg-slate-50 transition-colors">
                                <td className="p-4">
                                    {isMerged ? (
                                        <div className="font-bold text-slate-700">{t.name}</div>
                                    ) : (
                                        <input
                                            type="text"
                                            defaultValue={t.name}
                                            onBlur={(e) => updateNameOnServer(t.id, e.target.value)}
                                            className="w-full bg-transparent font-bold text-slate-700 focus:bg-white focus:ring-2 focus:ring-blue-300 rounded px-2 -ml-2 outline-none border-none"
                                        />
                                    )}
                                    <div className="text-[10px] text-slate-400 uppercase mt-1">
                                        {isMerged ? `${t.count} items samengevoegd` : (t.category || "Geen categorie")}
                                    </div>
                                </td>
                                <td className={`p-4 text-right font-mono font-bold text-lg ${t.amount < 0 ? "text-red-500" : "text-emerald-600"}`}>
                                    € {t.amount.toFixed(2)}
                                </td>
                            </tr>
                        ))}
                        {transactions.length === 0 && (
                            <tr>
                                <td colSpan="2" className="p-20 text-center text-slate-300 italic">Geen transacties. Upload een CSV bestand.</td>
                            </tr>
                        )}
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    );
};

export default App;