import React, { useState } from "react";
import { addDoc, collection, doc, serverTimestamp, updateDoc } from "firebase/firestore";
import { httpsCallable } from "firebase/functions";
import { db, functions } from "../firebase";
import { AdminSharedProps } from "./OverviewAndUsers";

export function SubjectsSection({ p }: { p: AdminSharedProps }) {
  const [nameEn, setNameEn] = useState("");
  const [nameBn, setNameBn] = useState("");
  const [descEn, setDescEn] = useState("");
  const [descBn, setDescBn] = useState("");
  const [order, setOrder] = useState(1);

  async function createSubject(e: React.FormEvent) {
    e.preventDefault();
    await addDoc(collection(db, "subjects"), {
      nameEn: nameEn.trim(),
      nameBn: nameBn.trim() || nameEn.trim(),
      descriptionEn: descEn.trim(),
      descriptionBn: descBn.trim() || descEn.trim(),
      iconName: "school",
      colorHex: "#F5B942",
      order: Number(order) || 1,
      archived: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    setNameEn("");
    setNameBn("");
    setDescEn("");
    setDescBn("");
    p.notify("Subject created");
    await p.refreshData();
  }

  async function toggleArchive(s: Record<string, any>) {
    await updateDoc(doc(db, "subjects", s.id), {
      archived: !s.archived,
      updatedAt: serverTimestamp(),
    });
    await p.refreshData();
  }

  return (
    <div className="grid-2">
      <div className="card">
        <h3>Create Bilingual Subject</h3>
        <form onSubmit={createSubject} className="form-grid">
          <div>
            <label className="field-label">Name (English)</label>
            <input className="input" value={nameEn} onChange={(e) => setNameEn(e.target.value)} required />
          </div>
          <div>
            <label className="field-label">Name (বাংলা)</label>
            <input className="input" value={nameBn} onChange={(e) => setNameBn(e.target.value)} required />
          </div>
          <div>
            <label className="field-label">Description (EN)</label>
            <input className="input" value={descEn} onChange={(e) => setDescEn(e.target.value)} />
          </div>
          <div>
            <label className="field-label">Description (BN)</label>
            <input className="input" value={descBn} onChange={(e) => setDescBn(e.target.value)} />
          </div>
          <div>
            <label className="field-label">Display Order</label>
            <input className="input" type="number" value={order} onChange={(e) => setOrder(Number(e.target.value))} />
          </div>
          <div style={{ display: "flex", alignItems: "flex-end" }}>
            <button className="btn btn-primary" type="submit">Add Subject</button>
          </div>
        </form>
      </div>

      <div className="card">
        <h3>Subjects Directory ({p.subjects.length})</h3>
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>EN</th><th>BN</th><th>Status</th><th>Action</th></tr>
            </thead>
            <tbody>
              {p.subjects.map((s) => (
                <tr key={s.id}>
                  <td>{s.nameEn}</td>
                  <td>{s.nameBn}</td>
                  <td><span className={`pill ${s.archived ? "bad" : "ok"}`}>{s.archived ? "archived" : "active"}</span></td>
                  <td><button className="btn" onClick={() => toggleArchive(s)}>{s.archived ? "Unarchive" : "Archive"}</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function CategoriesSection({ p }: { p: AdminSharedProps }) {
  const [subjectId, setSubjectId] = useState(p.subjects[0]?.id || "");
  const [nameEn, setNameEn] = useState("");
  const [nameBn, setNameBn] = useState("");
  const [order, setOrder] = useState(1);

  async function createCategory(e: React.FormEvent) {
    e.preventDefault();
    const sId = subjectId || p.subjects[0]?.id;
    if (!sId) {
      p.notify("Create a Subject first.");
      return;
    }
    await addDoc(collection(db, "categories"), {
      subjectId: sId,
      nameEn: nameEn.trim(),
      nameBn: nameBn.trim() || nameEn.trim(),
      order: Number(order) || 1,
      archived: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    setNameEn("");
    setNameBn("");
    p.notify("Category created");
    await p.refreshData();
  }

  return (
    <div className="grid-2">
      <div className="card">
        <h3>Create Subject Category</h3>
        <form onSubmit={createCategory} className="form-grid">
          <div>
            <label className="field-label">Subject</label>
            <select className="select" value={subjectId} onChange={(e) => setSubjectId(e.target.value)}>
              <option value="">-- Select Subject --</option>
              {p.subjects.map((s) => <option key={s.id} value={s.id}>{s.nameEn}</option>)}
            </select>
          </div>
          <div>
            <label className="field-label">Category Name (EN)</label>
            <input className="input" value={nameEn} onChange={(e) => setNameEn(e.target.value)} required />
          </div>
          <div>
            <label className="field-label">Category Name (BN)</label>
            <input className="input" value={nameBn} onChange={(e) => setNameBn(e.target.value)} />
          </div>
          <div>
            <label className="field-label">Order</label>
            <input className="input" type="number" value={order} onChange={(e) => setOrder(Number(e.target.value))} />
          </div>
          <div style={{ display: "flex", alignItems: "flex-end" }}>
            <button className="btn btn-primary" type="submit">Add Category</button>
          </div>
        </form>
      </div>

      <div className="card">
        <h3>Categories ({p.categories.length})</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Subject</th><th>EN</th><th>BN</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>
              {p.categories.map((cat) => (
                <tr key={cat.id}>
                  <td>{p.subjects.find((s) => s.id === cat.subjectId)?.nameEn || cat.subjectId}</td>
                  <td>{cat.nameEn}</td>
                  <td>{cat.nameBn}</td>
                  <td><span className={`pill ${cat.archived ? "bad" : "ok"}`}>{cat.archived ? "archived" : "active"}</span></td>
                  <td>
                    <button
                      className="btn"
                      onClick={async () => {
                        await updateDoc(doc(db, "categories", cat.id), { archived: !cat.archived, updatedAt: serverTimestamp() });
                        await p.refreshData();
                      }}
                    >
                      {cat.archived ? "Unarchive" : "Archive"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function ManualQuestionBuilderSection({ p }: { p: AdminSharedProps }) {
  const [selectedSubject, setSelectedSubject] = useState(p.subjects[0]?.id || "");
  const [selectedBank, setSelectedBank] = useState(p.banks[0]?.id || "");
  const [qEn, setQEn] = useState("");
  const [qBn, setQBn] = useState("");
  const [optAEn, setOptAEn] = useState("");
  const [optBEn, setOptBEn] = useState("");
  const [optCEn, setOptCEn] = useState("");
  const [optDEn, setOptDEn] = useState("");
  const [correct, setCorrect] = useState("A");
  const [expEn, setExpEn] = useState("");
  const [difficulty, setDifficulty] = useState("medium");

  async function addQuestion(e: React.FormEvent) {
    e.preventDefault();
    const bankId = selectedBank || p.banks[0]?.id;
    const subj = selectedSubject || p.subjects[0]?.id;
    if (!bankId || !subj) {
      p.notify("Create/select a Subject and Question Bank first.");
      return;
    }
    await addDoc(collection(db, "questions"), {
      subjectId: subj,
      bankId,
      topic: "Manual",
      language: "bilingual",
      questionTextEn: qEn.trim(),
      questionTextBn: qBn.trim() || qEn.trim(),
      optionAEn: optAEn.trim(),
      optionBEn: optBEn.trim(),
      optionCEn: optCEn.trim(),
      optionDEn: optDEn.trim(),
      optionABn: optAEn.trim(),
      optionBBn: optBEn.trim(),
      optionCBn: optCEn.trim(),
      optionDBn: optDEn.trim(),
      correctOption: correct,
      explanationEn: expEn.trim(),
      explanationBn: expEn.trim(),
      difficulty,
      marks: 1,
      negativeMarks: 0.25,
      status: "approved",
      aiGenerated: false,
      version: 1,
      createdBy: p.actorUid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    setQEn("");
    setQBn("");
    setOptAEn("");
    setOptBEn("");
    setOptCEn("");
    setOptDEn("");
    setExpEn("");
    p.notify("Approved question added to bank");
    await p.refreshData();
  }

  return (
    <div className="grid-2">
      <div className="card">
        <h3>Manual Question Builder</h3>
        <form onSubmit={addQuestion} className="form-grid">
          <div>
            <label className="field-label">Subject</label>
            <select className="select" value={selectedSubject} onChange={(e) => setSelectedSubject(e.target.value)}>
              <option value="">-- Select Subject --</option>
              {p.subjects.map((s) => <option key={s.id} value={s.id}>{s.nameEn}</option>)}
            </select>
          </div>
          <div>
            <label className="field-label">Target Question Bank</label>
            <select className="select" value={selectedBank} onChange={(e) => setSelectedBank(e.target.value)}>
              <option value="">-- Select Bank --</option>
              {p.banks.map((b) => <option key={b.id} value={b.id}>{b.titleEn}</option>)}
            </select>
          </div>
          <div>
            <label className="field-label">Question Stem (EN)</label>
            <input className="input" value={qEn} onChange={(e) => setQEn(e.target.value)} required />
          </div>
          <div>
            <label className="field-label">Question Stem (BN)</label>
            <input className="input" value={qBn} onChange={(e) => setQBn(e.target.value)} />
          </div>
          <div><label className="field-label">Option A</label><input className="input" value={optAEn} onChange={(e) => setOptAEn(e.target.value)} required /></div>
          <div><label className="field-label">Option B</label><input className="input" value={optBEn} onChange={(e) => setOptBEn(e.target.value)} required /></div>
          <div><label className="field-label">Option C</label><input className="input" value={optCEn} onChange={(e) => setOptCEn(e.target.value)} required /></div>
          <div><label className="field-label">Option D</label><input className="input" value={optDEn} onChange={(e) => setOptDEn(e.target.value)} required /></div>
          <div>
            <label className="field-label">Correct Option</label>
            <select className="select" value={correct} onChange={(e) => setCorrect(e.target.value)}>
              <option value="A">A</option><option value="B">B</option><option value="C">C</option><option value="D">D</option>
            </select>
          </div>
          <div>
            <label className="field-label">Difficulty</label>
            <select className="select" value={difficulty} onChange={(e) => setDifficulty(e.target.value)}>
              <option value="easy">easy</option><option value="medium">medium</option><option value="hard">hard</option>
            </select>
          </div>
          <div><label className="field-label">Explanation</label><input className="input" value={expEn} onChange={(e) => setExpEn(e.target.value)} /></div>
          <div style={{ display: "flex", alignItems: "flex-end" }}>
            <button className="btn btn-primary" type="submit">Save Approved MCQ</button>
          </div>
        </form>
      </div>

      <div className="card">
        <h3>Live Student Preview</h3>
        <div className="card" style={{ background: "var(--surface-2)" }}>
          <div className="pill warn" style={{ marginBottom: 8 }}>{difficulty.toUpperCase()}</div>
          <h4 style={{ marginTop: 4 }}>{qEn || "Your question stem appears here..."}</h4>
          {qBn && <p className="metric-label">{qBn}</p>}
          <ul style={{ listStyle: "none", padding: 0, display: "grid", gap: 6 }}>
            {([["A", optAEn], ["B", optBEn], ["C", optCEn], ["D", optDEn]] as const).map(([k, val]) => (
              <li key={k} style={{ padding: 8, borderRadius: 8, border: "1px solid var(--border)" }}>
                <strong>{k}.</strong> {val || `Option ${k}`} {correct === k && <span className="pill ok">Answer</span>}
              </li>
            ))}
          </ul>
          {expEn && <p className="metric-label">Explanation: {expEn}</p>}
        </div>
      </div>
    </div>
  );
}

export function QuestionBankSection({ p }: { p: AdminSharedProps }) {
  const [bankTitleEn, setBankTitleEn] = useState("");
  const [bankTitleBn, setBankTitleBn] = useState("");
  const [selectedSubject, setSelectedSubject] = useState(p.subjects[0]?.id || "");
  const [selectedBank, setSelectedBank] = useState(p.banks[0]?.id || "");
  const [importFormat, setImportFormat] = useState<"csv" | "json">("csv");
  const [rawImport, setRawImport] = useState("");
  const [busy, setBusy] = useState(false);

  async function createBank(e: React.FormEvent) {
    e.preventDefault();
    const subj = selectedSubject || p.subjects[0]?.id || "general";
    const ref = await addDoc(collection(db, "question_banks"), {
      subjectId: subj,
      titleEn: bankTitleEn.trim(),
      titleBn: bankTitleBn.trim() || bankTitleEn.trim(),
      questionCount: 0,
      status: "active",
      createdBy: p.actorUid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    setBankTitleEn("");
    setBankTitleBn("");
    setSelectedBank(ref.id);
    p.notify("Question bank created");
    await p.refreshData();
  }

  async function runBulkImport() {
    const bankId = selectedBank || p.banks[0]?.id;
    const subj = selectedSubject || p.subjects[0]?.id;
    if (!bankId || !subj || !rawImport.trim()) {
      p.notify("Select Subject & Bank and paste CSV/JSON rows.");
      return;
    }
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "validateAndImportQuestionFile");
      const res: any = await fn({
        subjectId: subj,
        bankId,
        format: importFormat,
        rawContent: rawImport,
        autoApprove: true,
      });
      p.notify(`Imported ${res.data.importedCount} questions (duplicates skipped: ${res.data.duplicateRows?.length || 0})`);
      setRawImport("");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Bulk import failed");
    } finally {
      setBusy(false);
    }
  }

  async function setQuestionStatus(id: string, status: string) {
    await updateDoc(doc(db, "questions", id), { status, updatedAt: serverTimestamp() });
    await p.refreshData();
  }

  return (
    <div>
      <div className="grid-2">
        <div className="card">
          <h3>Create Question Bank</h3>
          <form onSubmit={createBank} className="form-grid">
            <div>
              <label className="field-label">Subject</label>
              <select className="select" value={selectedSubject} onChange={(e) => setSelectedSubject(e.target.value)}>
                <option value="">-- Select Subject --</option>
                {p.subjects.map((s) => <option key={s.id} value={s.id}>{s.nameEn}</option>)}
              </select>
            </div>
            <div>
              <label className="field-label">Bank Title (EN)</label>
              <input className="input" value={bankTitleEn} onChange={(e) => setBankTitleEn(e.target.value)} required />
            </div>
            <div>
              <label className="field-label">Bank Title (BN)</label>
              <input className="input" value={bankTitleBn} onChange={(e) => setBankTitleBn(e.target.value)} />
            </div>
            <div style={{ display: "flex", alignItems: "flex-end" }}>
              <button className="btn btn-primary" type="submit">Create Bank</button>
            </div>
          </form>
        </div>

        <div className="card">
          <h3>Bulk Import (CSV / JSON with Validation & Dedup)</h3>
          <div className="form-grid" style={{ marginBottom: 8 }}>
            <select className="select" value={selectedBank} onChange={(e) => setSelectedBank(e.target.value)}>
              <option value="">-- Target Bank --</option>
              {p.banks.map((b) => <option key={b.id} value={b.id}>{b.titleEn}</option>)}
            </select>
            <select className="select" value={importFormat} onChange={(e) => setImportFormat(e.target.value as "csv" | "json")}>
              <option value="csv">CSV</option>
              <option value="json">JSON</option>
            </select>
          </div>
          <textarea
            className="textarea mono"
            placeholder="questionTextEn,questionTextBn,optionAEn,optionBEn,optionCEn,optionDEn,correctOption,difficulty,marks,negativeMarks"
            value={rawImport}
            onChange={(e) => setRawImport(e.target.value)}
          />
          <button className="btn btn-primary" style={{ marginTop: 8 }} disabled={busy} onClick={runBulkImport}>
            {busy ? "Importing..." : "Validate & Import"}
          </button>
        </div>
      </div>

      <div className="card">
        <h3>Questions ({p.questions.length})</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Stem</th><th>Correct</th><th>Difficulty</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
              {p.questions.slice(0, 50).map((q) => (
                <tr key={q.id}>
                  <td>{q.questionTextEn}</td>
                  <td><span className="pill warn">{q.correctOption}</span></td>
                  <td>{q.difficulty}</td>
                  <td><span className={`pill ${q.status === "approved" ? "ok" : "warn"}`}>{q.status}</span></td>
                  <td className="row-actions">
                    {q.status !== "approved" && (
                      <button className="btn btn-primary" onClick={() => setQuestionStatus(q.id, "approved")}>Approve</button>
                    )}
                    <button className="btn" onClick={() => setQuestionStatus(q.id, "archived")}>Archive</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function AiGeneratorSection({ p }: { p: AdminSharedProps }) {
  const [subjectId, setSubjectId] = useState(p.subjects[0]?.id || "");
  const [bankId, setBankId] = useState(p.banks[0]?.id || "");
  const [topic, setTopic] = useState("");
  const [count, setCount] = useState(5);
  const [difficulty, setDifficulty] = useState("medium");
  const [busy, setBusy] = useState(false);

  async function generateDrafts(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "generateGeminiQuestionDraft");
      const res: any = await fn({
        subjectId: subjectId || p.subjects[0]?.id,
        bankId: bankId || p.banks[0]?.id,
        topic,
        count,
        difficulty,
        language: "bilingual",
      });
      p.notify(`Generated ${res.data.count} AI draft questions (Job ${res.data.jobId || ""}).`);
      setTopic("");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "AI generation failed");
    } finally {
      setBusy(false);
    }
  }

  async function cancelJob(jobId: string) {
    const fn = httpsCallable(functions, "cancelGeminiGeneration");
    await fn({ jobId });
    p.notify(`Cancelled Gemini job ${jobId}`);
    await p.refreshData();
  }

  return (
    <div>
      <div className="card">
        <h3>Server-Side Gemini AI Draft Generator</h3>
        <p className="metric-label">
          API calls run strictly in Cloud Functions using Firebase Secret Manager. Generated items enter <code>draft</code> state for editorial approval before joining student exams.
        </p>
        <form onSubmit={generateDrafts} className="form-grid" style={{ marginBottom: 16 }}>
          <div>
            <label className="field-label">Subject</label>
            <select className="select" value={subjectId} onChange={(e) => setSubjectId(e.target.value)}>
              <option value="">-- Select Subject --</option>
              {p.subjects.map((s) => <option key={s.id} value={s.id}>{s.nameEn}</option>)}
            </select>
          </div>
          <div>
            <label className="field-label">Question Bank</label>
            <select className="select" value={bankId} onChange={(e) => setBankId(e.target.value)}>
              <option value="">-- Select Bank --</option>
              {p.banks.map((b) => <option key={b.id} value={b.id}>{b.titleEn}</option>)}
            </select>
          </div>
          <div>
            <label className="field-label">Topic / Curriculum Prompt</label>
            <input className="input" value={topic} onChange={(e) => setTopic(e.target.value)} placeholder="e.g. Bangladesh Liberation War 1971" required />
          </div>
          <div>
            <label className="field-label">Count (1–20)</label>
            <input className="input" type="number" min={1} max={20} value={count} onChange={(e) => setCount(Number(e.target.value))} />
          </div>
          <div>
            <label className="field-label">Difficulty</label>
            <select className="select" value={difficulty} onChange={(e) => setDifficulty(e.target.value)}>
              <option value="easy">easy</option><option value="medium">medium</option><option value="hard">hard</option>
            </select>
          </div>
          <div style={{ display: "flex", alignItems: "flex-end" }}>
            <button className="btn btn-primary" disabled={busy} type="submit">
              {busy ? "Generating via Gemini..." : "Generate Drafts"}
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <h3>Gemini Generation Jobs ({p.aiJobs.length})</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Topic</th><th>Requested / Generated</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>
              {p.aiJobs.map((j) => (
                <tr key={j.id}>
                  <td>{j.topic}</td>
                  <td>{j.generatedCount || 0} / {j.requestedCount || 0}</td>
                  <td><span className={`pill ${j.status === "completed" ? "ok" : j.status === "failed" ? "bad" : "warn"}`}>{j.status}</span></td>
                  <td>
                    {(j.status === "queued" || j.status === "running") && (
                      <button className="btn btn-danger" onClick={() => cancelJob(j.id)}>Cancel</button>
                    )}
                  </td>
                </tr>
              ))}
              {p.aiJobs.length === 0 && <tr><td colSpan={4} className="metric-label">No generation jobs logged yet.</td></tr>}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function AiReviewQueueSection({ p }: { p: AdminSharedProps }) {
  const drafts = p.questions.filter((q) => q.status === "draft");
  const [busyId, setBusyId] = useState<string | null>(null);

  async function decide(questionId: string, action: "approve" | "reject") {
    setBusyId(questionId);
    try {
      const fn = httpsCallable(functions, "approveQuestionDraft");
      await fn({ questionId, action });
      p.notify(`Question ${action === "approve" ? "approved" : "archived"}`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Action failed");
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="card">
      <h3>AI & Editorial Review Queue ({drafts.length} pending drafts)</h3>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Source</th><th>Topic</th><th>English</th><th>Bengali</th><th>Correct</th><th>Actions</th></tr></thead>
          <tbody>
            {drafts.map((q) => (
              <tr key={q.id}>
                <td><span className="pill warn">{q.aiGenerated ? "Gemini AI" : "Manual"}</span></td>
                <td>{q.topic}</td>
                <td>{q.questionTextEn}</td>
                <td>{q.questionTextBn}</td>
                <td><span className="pill">{q.correctOption}</span></td>
                <td className="row-actions">
                  <button className="btn btn-primary" disabled={busyId === q.id} onClick={() => decide(q.id, "approve")}>Approve</button>
                  <button className="btn btn-danger" disabled={busyId === q.id} onClick={() => decide(q.id, "reject")}>Reject</button>
                </td>
              </tr>
            ))}
            {drafts.length === 0 && <tr><td colSpan={6} className="metric-label">No draft questions pending review.</td></tr>}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function QuizSheetsSection({ p }: { p: AdminSharedProps }) {
  const [subjectId, setSubjectId] = useState(p.subjects[0]?.id || "");
  const [categoryId, setCategoryId] = useState("");
  const [bankId, setBankId] = useState(p.banks[0]?.id || "");
  const [titleEn, setTitleEn] = useState("");
  const [titleBn, setTitleBn] = useState("");
  const [questionCount, setQuestionCount] = useState(10);
  const [durationSeconds, setDurationSeconds] = useState(600);
  const [answerPolicy, setAnswerPolicy] = useState("lock_on_first_select");
  const [accessType, setAccessType] = useState<"free" | "paid_pack" | "approved_access">("free");
  const [priceBdt, setPriceBdt] = useState(0);
  const [rewardBdt, setRewardBdt] = useState(0);
  const [aiPersonalized, setAiPersonalized] = useState(false);
  const [learningPointsCost, setLearningPointsCost] = useState(0);
  const [pauseOnNetworkLoss, setPauseOnNetworkLoss] = useState(false);
  const [delayedResultRelease, setDelayedResultRelease] = useState(false);
  const [sheetCode, setSheetCode] = useState("QZ2026");

  async function createSheet(e: React.FormEvent) {
    e.preventDefault();
    const sId = subjectId || p.subjects[0]?.id;
    const bId = bankId || p.banks[0]?.id;
    if (!sId || !bId) {
      p.notify("Select Subject and Question Bank.");
      return;
    }
    const approvedInBank = p.questions.filter((q) => q.bankId === bId && q.status === "approved").length;
    if (approvedInBank < questionCount) {
      p.notify(`Warning: Bank only has ${approvedInBank} approved questions; sheet needs ${questionCount}. Creating as draft.`);
    }
    await addDoc(collection(db, "quiz_sheets"), {
      subjectId: sId,
      categoryId: categoryId || null,
      bankId: bId,
      titleEn: titleEn.trim(),
      titleBn: titleBn.trim() || titleEn.trim(),
      descriptionEn: accessType === "paid_pack" ? "Paid Educational Study Pack (৳ BDT)" : "Randomized timed MCQ assessment",
      descriptionBn: accessType === "paid_pack" ? "পেইড শিক্ষামূলক স্টাডি প্যাক (৳ টাকা)" : "এলোমেলো সময়নিয়ন্ত্রিত এমসিকিউ পরীক্ষা",
      questionCount: Number(questionCount),
      durationSeconds: Number(durationSeconds),
      marksPerQuestion: 1,
      negativeMarks: 0.25,
      passPercentage: 40,
      attemptLimit: 5,
      answerPolicy,
      pauseOnNetworkLoss,
      delayedResultRelease,
      difficulty: "mixed",
      language: "bilingual",
      accessType,
      priceBdt: accessType === "paid_pack" ? Math.max(0, Number(priceBdt) || 0) : 0,
      rewardBdt: Math.max(0, Number(rewardBdt) || 0),
      aiPersonalized,
      learningPointsCost: Math.max(0, Number(learningPointsCost) || 0),
      featured: true,
      dailyChallenge: false,
      certificateEnabled: true,
      status: approvedInBank >= questionCount ? "published" : "draft",
      sheetCode: sheetCode.trim().toUpperCase(),
      createdBy: p.actorUid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    setTitleEn("");
    setTitleBn("");
    p.notify("Quiz sheet saved");
    await p.refreshData();
  }

  return (
    <div>
      <div className="card">
        <h3>Quiz Sheet & Paid Educational Pack Builder</h3>
        <form onSubmit={createSheet} className="form-grid">
          <div>
            <label className="field-label">Subject</label>
            <select className="select" value={subjectId} onChange={(e) => setSubjectId(e.target.value)}>
              <option value="">-- Select --</option>
              {p.subjects.map((s) => <option key={s.id} value={s.id}>{s.nameEn}</option>)}
            </select>
          </div>
          <div>
            <label className="field-label">Category (Optional)</label>
            <select className="select" value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
              <option value="">-- Any --</option>
              {p.categories.filter((c) => !subjectId || c.subjectId === subjectId).map((c) => (
                <option key={c.id} value={c.id}>{c.nameEn}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="field-label">Question Bank</label>
            <select className="select" value={bankId} onChange={(e) => setBankId(e.target.value)}>
              <option value="">-- Select --</option>
              {p.banks.map((b) => <option key={b.id} value={b.id}>{b.titleEn}</option>)}
            </select>
          </div>
          <div><label className="field-label">Title (EN)</label><input className="input" value={titleEn} onChange={(e) => setTitleEn(e.target.value)} required /></div>
          <div><label className="field-label">Title (BN)</label><input className="input" value={titleBn} onChange={(e) => setTitleBn(e.target.value)} /></div>
          <div><label className="field-label">Question Count</label><input className="input" type="number" min={1} max={200} value={questionCount} onChange={(e) => setQuestionCount(Number(e.target.value))} /></div>
          <div><label className="field-label">Duration (sec)</label><input className="input" type="number" min={30} max={14400} value={durationSeconds} onChange={(e) => setDurationSeconds(Number(e.target.value))} /></div>
          <div>
            <label className="field-label">Access Type</label>
            <select className="select" value={accessType} onChange={(e) => setAccessType(e.target.value as any)}>
              <option value="free">free (Open Educational)</option>
              <option value="paid_pack">paid_pack (Paid Educational Pack ৳)</option>
              <option value="approved_access">approved_access (Coupon / Admin Grant)</option>
            </select>
          </div>
          {accessType === "paid_pack" && (
            <div>
              <label className="field-label">Pack Price (BDT ৳)</label>
              <input className="input" type="number" min={0} max={500000} value={priceBdt} onChange={(e) => setPriceBdt(Number(e.target.value))} />
            </div>
          )}
          <div>
            <label className="field-label">Winner Pass Prize (৳ Reward BDT)</label>
            <input className="input" type="number" min={0} max={50000} value={rewardBdt} onChange={(e) => setRewardBdt(Number(e.target.value))} />
          </div>
          <div>
            <label className="field-label">Learning Points Unlock Cost (0 = disabled)</label>
            <input className="input" type="number" min={0} value={learningPointsCost} onChange={(e) => setLearningPointsCost(Number(e.target.value))} />
          </div>
          <div>
            <label className="field-label">Answer Lock Policy</label>
            <select className="select" value={answerPolicy} onChange={(e) => setAnswerPolicy(e.target.value)}>
              <option value="lock_on_first_select">lock_on_first_select</option>
              <option value="editable_until_submit">editable_until_submit</option>
            </select>
          </div>
          <div><label className="field-label">QR / Deep-Link Code</label><input className="input mono" value={sheetCode} onChange={(e) => setSheetCode(e.target.value)} required /></div>
          <div style={{ display: "flex", alignItems: "center", gap: 12, flexWrap: "wrap" }}>
            <label><input type="checkbox" checked={aiPersonalized} onChange={(e) => setAiPersonalized(e.target.checked)} /> AI Personalized Quiz (Gemini)</label>
            <label><input type="checkbox" checked={pauseOnNetworkLoss} onChange={(e) => setPauseOnNetworkLoss(e.target.checked)} /> Pause on Network Loss</label>
            <label><input type="checkbox" checked={delayedResultRelease} onChange={(e) => setDelayedResultRelease(e.target.checked)} /> Delayed Result Release</label>
          </div>
          <div style={{ display: "flex", alignItems: "flex-end" }}>
            <button className="btn btn-primary" type="submit">Create Quiz Sheet</button>
          </div>
        </form>
      </div>

      <div className="card">
        <h3>Quiz Sheets ({p.sheets.length})</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Code</th><th>Title</th><th>Access / Price (৳)</th><th>Qs / Sec</th><th>Policy</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>
              {p.sheets.map((sh) => (
                <tr key={sh.id}>
                  <td className="mono">{sh.sheetCode}</td>
                  <td>{sh.titleEn}</td>
                  <td>
                    <span className={`pill ${sh.accessType === "paid_pack" ? "warn" : "ok"}`}>
                      {sh.accessType === "paid_pack" ? `৳${sh.priceBdt || 0}` : sh.accessType}
                    </span>
                  </td>
                  <td>{sh.questionCount} / {sh.durationSeconds}s</td>
                  <td>{sh.answerPolicy}</td>
                  <td><span className={`pill ${sh.status === "published" ? "ok" : "warn"}`}>{sh.status}</span></td>
                  <td className="row-actions">
                    <button
                      className="btn"
                      onClick={async () => {
                        const next = sh.status === "published" ? "closed" : "published";
                        await updateDoc(doc(db, "quiz_sheets", sh.id), { status: next, updatedAt: serverTimestamp() });
                        await p.refreshData();
                      }}
                    >
                      {sh.status === "published" ? "Close" : "Publish"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function RandomizationRulesSection({ p }: { p: AdminSharedProps }) {
  return (
    <div className="card">
      <h3>Randomization & Anti-Cheating Rules per Sheet</h3>
      <p className="metric-label">
        Server-side Fisher-Yates question sampling runs inside <code>createQuizSession</code>, reading exclusively from approved bank items and storing answer keys privately in <code>quiz_session_keys</code>.
      </p>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Sheet</th><th>Answer Policy</th><th>Pause on Loss</th><th>Delayed Release</th><th>Toggle Policy</th></tr></thead>
          <tbody>
            {p.sheets.map((sh) => (
              <tr key={sh.id}>
                <td>{sh.titleEn} ({sh.sheetCode})</td>
                <td><span className="pill warn">{sh.answerPolicy}</span></td>
                <td>{String(Boolean(sh.pauseOnNetworkLoss))}</td>
                <td>{String(Boolean(sh.delayedResultRelease))}</td>
                <td>
                  <button
                    className="btn"
                    onClick={async () => {
                      const next = sh.answerPolicy === "lock_on_first_select" ? "editable_until_submit" : "lock_on_first_select";
                      await updateDoc(doc(db, "quiz_sheets", sh.id), { answerPolicy: next, updatedAt: serverTimestamp() });
                      p.notify(`Updated policy -> ${next}`);
                      await p.refreshData();
                    }}
                  >
                    Switch Answer Policy
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
