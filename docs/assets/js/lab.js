/* The labs: run Scala, and ask a database questions. */
(function () {
  const D = document, base = new URL("../..", D.currentScript.src.split("?")[0].replace(/[^/]*$/, "")).href;
  const el = (t, c, h) => { const e = D.createElement(t); if (c) e.className = c; if (h != null) e.textContent = h; return e; };
  const btn = (text, fn, c) => { const b = el("button", c || "", text); b.type = "button"; b.onclick = fn; return b; };
  const esc = s => s.replace(/[&<>]/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;" })[c]);
  const KW = { scala: "abstract case catch class def do else extends false final finally for forSome if implicit import lazy match new null object override package private protected return sealed super this throw trait try true type val var while with yield", sql: "add all alter and as asc begin by case check column commit count create cross default delete desc distinct drop else end except exists explain foreign from full group having in index inner insert integer intersect into is join key lag lead left like limit merge not null on or order outer over partition pragma primary query rank references rollback row_number select set strict sum table text then transaction union unique update using values view when where with" };
  function paint(s, lang) {
    if (!KW[lang]) return esc(s);
    const words = new Set(KW[lang].split(" ")), com = lang === "sql" ? "--[^\\n]*" : "\\/\\/[^\\n]*|\\/\\*[\\s\\S]*?\\*\\/", str = lang === "sql" ? "'(?:[^']|'')*'" : '"""[\\s\\S]*?"""|"(?:\\\\.|[^"\\\\\\n])*"|\'(?:\\\\.|[^\'\\\\\\n])\'';
    let out = "", i = 0; const re = new RegExp(`(${com})|(${str})|\\b(\\d[\\d_.]*[LdDfF]?)\\b|([A-Za-z_]\\w*)`, "g");
    for (const m of s.matchAll(re)) { out += esc(s.slice(i, m.index)); i = m.index + m[0].length; const w = m[4]; out += m[1] ? wrap("c", esc(m[0])) : m[2] ? wrap("s", esc(m[0])) : m[3] ? wrap("n", m[0]) : words.has(lang === "sql" ? w.toLowerCase() : w) ? wrap("k", w) : /^[A-Z]/.test(w) && lang === "scala" ? wrap("t", w) : s[i] === "(" ? wrap("f", w) : w; }
    return out + esc(s.slice(i));
  }
  const wrap = (c, s) => s.split("\n").map(x => `<i class="${c}">${x}</i>`).join("\n");
  const langOf = f => /\.scala$|\.sbt$/.test(f) ? "scala" : /\.sql$/.test(f) ? "sql" : "";

  /* A small editor: coloured text behind a normal text box. */
  function editor(files, open, change) {
    const start = { ...files }, box = el("div"), tabs = el("div", "tabs"), ed = el("div", "ed"), pre = el("pre"), ta = el("textarea"); let cur = open || Object.keys(files)[0], marks = {};
    ta.spellcheck = false; ta.setAttribute("autocapitalize", "off"); ta.setAttribute("autocomplete", "off"); ta.wrap = "off"; pre.setAttribute("aria-hidden", "true"); ed.append(pre, ta); box.append(tabs, ed);
    const draw = () => { pre.innerHTML = paint(files[cur], langOf(cur)).split("\n").map((l, i) => `<span class="row${marks.now === i + 1 ? " now" : ""}${(marks.err || []).includes(i + 1) ? " err" : ""}" data-n="${i + 1}">${l || " "}</span>`).join(""); pre.scrollTop = ta.scrollTop; pre.scrollLeft = ta.scrollLeft; };
    const show = f => { cur = f; ta.value = files[f]; ta.setAttribute("aria-label", `Code of ${f}. Press Escape, then Tab, to leave the editor.`); ed.style.setProperty("--h", Math.min(26, Math.max(7, files[f].split("\n").length * 1.17 + 1.9)) + "rem"); tabs.replaceChildren(...Object.keys(files).map(k => { const b = btn(k, () => { marks = {}; show(k); change && change("tab"); }); b.setAttribute("aria-pressed", k === cur); return b; })); tabs.hidden = Object.keys(files).length < 2; ta.scrollTop = 0; draw(); };
    let esc_ = false; ta.addEventListener("input", () => { files[cur] = ta.value; marks = {}; draw(); change && change("text"); }); ta.addEventListener("scroll", () => { pre.scrollTop = ta.scrollTop; pre.scrollLeft = ta.scrollLeft; });
    ta.addEventListener("keydown", e => { if (e.key === "Escape") { esc_ = true; return; } if (e.key === "Tab" && !esc_ && !e.shiftKey) { e.preventDefault(); D.execCommand("insertText", false, "  "); } else if (e.key === "Enter" && !e.ctrlKey && !e.metaKey) { const l = ta.value.slice(0, ta.selectionStart).split("\n").pop(), ind = l.match(/^\s*/)[0] + (/\{\s*$/.test(l) ? ("  ") : ""); if (ind) { e.preventDefault(); D.execCommand("insertText", false, "\n" + ind); } } if (e.key !== "Shift") esc_ = false; });
    show(cur);
    return { box, ta, files, get cur() { return cur; }, show, reset() { Object.assign(files, start); marks = {}; show(cur); }, mark(m) { marks = m; draw(); const n = m.now || (m.err || [])[0]; if (n) { const h = parseFloat(getComputedStyle(pre).lineHeight); const y = (n - 1) * h; if (y < ta.scrollTop + h || y > ta.scrollTop + ta.clientHeight - 4 * h) ta.scrollTop = Math.max(0, y - ta.clientHeight / 2); pre.scrollTop = ta.scrollTop; } } };
  }

  /* The compiler lives in a separate worker, so a loop that never ends cannot freeze the page. */
  /* Scala programs run on Scastie, the free Scala playground of the Scala Center. The page sends the program there, and reads the result.
     BookRun is a small program around the reader's program. It gives the typed answers to readLine and marks the start of each test. */
  const API = "https://scastie.scala-lang.org/api/", MAX = 40000;
  const lit = s => '"' + s.replace(/[\\"$\u007f-\uffff]/g, c => c === "$" ? "$" : c === "\\" || c === '"' ? "\\" + c : "\\u" + c.charCodeAt(0).toString(16).padStart(4, "0")).replace(/\n/g, "\\n").replace(/\t/g, "\\t") + '"';
  const mainOf = t => { const p = (t.match(/^\s*package\s+([\w.]+)/m) || [])[1], all = [...t.matchAll(/^[ \t]*(?:private\s+)?object\s+(\w+)([^\n]*)/gm)]; for (const [i, m] of all.entries()) { const body = t.slice(m.index, i + 1 < all.length ? all[i + 1].index : t.length); if (/\bextends\s+App\b/.test(m[2]) || /\bdef\s+main\s*\(/.test(body)) return (p ? p + "." : "") + m[1]; } return ""; };
  /* Spark needs a library, no web page of its own, and silence in its log. Everything else is the same as for plain Scala. */
  const isSpark = t => /\borg\.apache\.spark\b/.test(t);
  const SPARK_START = `    val quiet = java.nio.file.Files.createTempFile("log4j2", ".properties")
    java.nio.file.Files.write(quiet, "rootLogger.level = off\\nrootLogger.appenderRef.a.ref = a\\nappender.a.type = Console\\nappender.a.name = a\\nappender.a.target = SYSTEM_ERR\\nappender.a.layout.type = PatternLayout\\n".getBytes("UTF-8"))
    List("log4j2.configurationFile" -> quiet.toString, "spark.ui.enabled" -> "false", "spark.sql.shuffle.partitions" -> "2", "spark.driver.host" -> "127.0.0.1", "spark.driver.bindAddress" -> "127.0.0.1", "spark.sql.session.timeZone" -> "UTC").foreach { case (k, v) => System.setProperty(k, v) }
`, SPARK_END = `
    org.apache.spark.sql.SparkSession.getDefaultSession.foreach(_.stop())`;
  const NOISE = /^(\[?(info|warn|error)\]? .*|\d\d\/\d\d\/\d\d \d\d:\d\d:\d\d (INFO|WARN|ERROR) .*|WARNING: .*|Using Spark's default log4j.*|SLF4J.*)$/;
  function wrapUp(code, jobs) {
    const sp = isSpark(code), go = (sp ? SPARK_START : "") + jobs.map((j, i) => `    __run(${i}, List[String](${(j.type || []).map(lit).join(", ")})) { ${j.call} }`).join("\n") + (sp ? SPARK_END : "");
    return code.replace(/\s*$/, "\n") + `
object BookRun {
  private class NeedInput extends RuntimeException
  private def __run(n: Int, answers: List[String])(body: => Unit): Unit = {
    println("\\u0006" + n + "\\u0007")
    var left = answers
    val in = new java.io.Reader {
      def close(): Unit = ()
      def read(b: Array[Char], off: Int, len: Int): Int = left match {
        case x :: more => left = more; Console.out.print("\\u0001" + x + "\\u0002\\n"); val s = x + "\\n"; s.getChars(0, s.length, b, off); s.length
        case Nil => Console.out.print("\\u0005"); throw new NeedInput
      }
    }
    try Console.withIn(in)(body) catch {
      case _: NeedInput => ()
      case e: Throwable => print("\\u0003" + e.toString.take(400) + e.getStackTrace.filter(f => f.getFileName == "main.scala" && !f.getClassName.startsWith("BookRun")).take(3).map(f => "\\n  at line " + f.getLineNumber).distinct.mkString + "\\u0004")
    }
    println()
  }
  def main(args: Array[String]): Unit = {
${go}
  }
}
`;
  }
  async function scastie(code) {
    const post = await fetch(API + "run", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ SbtInputs: { isWorksheetMode: false, code, target: { Scala2: { scalaVersion: "2.13.18" } }, libraries: [], librariesFromList: [], sbtConfigExtra: (isSpark(code) ? 'libraryDependencies += "org.apache.spark" %% "spark-sql" % "4.2.1"\n' : "") + 'scalacOptions ++= Seq("-deprecation", "-encoding", "UTF-8", "-feature")\nCompile / run / mainClass := Some("BookRun")', sbtConfigSaved: null, sbtPluginsConfigExtra: "", sbtPluginsConfigSaved: null, isShowingInUserProfile: false, forked: null } }) });
    if (!post.ok) throw new Error("busy"); const { base64UUID: key } = await post.json();
    return new Promise((ok, no) => {
      const es = new EventSource(API + "progress-sse/" + key), out = [], problems = [], seen = new Set(); let build = "";
      const end = x => { clearTimeout(t); es.close(); x instanceof Error ? no(x) : ok(x); }, t = setTimeout(() => end(new Error("slow")), isSpark(code) ? 120000 : 60000);
      es.onmessage = e => {
        const d = JSON.parse(e.data); if (seen.has(d.id)) return; seen.add(d.id);
        if (d.userOutput) out.push([d.id, d.userOutput.line]);
        if (d.buildOutput) build += d.buildOutput.line + "\n";
        (d.compilationInfos || []).forEach(p => problems.push({ line: p.line || 0, col: p.startColumn || 0, message: p.message, error: !!(p.severity && p.severity.Error), id: "" }));
        if (d.runtimeError) problems.push({ line: d.runtimeError.line || 0, message: d.runtimeError.message, error: true, id: "" });
        if (d.isDone) end({ text: out.sort((a, b) => a[0] - b[0]).map(x => x[1]).join("\n"), problems, timeout: d.isTimeout, build });
      };
    });
  }
  /* files: { name: text }. jobs: [{ call, type }]. The answer has one text for each job. */
  async function runScala(files, jobs, note = () => {}) {
    const names = Object.keys(files); let code = "", start = [], at = 1; names.forEach(f => { start.push([at, f]); const t = files[f].replace(/\s*$/, "\n"); code += t; at += t.split("\n").length - 1; });
    const sp = isSpark(code), full = wrapUp(code, jobs); let r; try { r = await scastie(full); if (sp && r.timeout && !r.problems.some(p => p.error)) { note("The first start took too long. Starting once more…"); r = await scastie(full); } } catch (e) { throw new Error(e.message === "slow" ? "The program ran for too long, so it was stopped. It may have a loop that never ends." : "The Scala service did not answer. Check your connection and try again in a minute. You can also copy the program and run it at scastie.scala-lang.org."); }
    r.problems.forEach(p => { p.own = p.line < at; if (p.own && names.length > 1) { const [s, f] = start.filter(x => x[0] <= p.line).pop() || [1, names[0]]; p.line -= s - 1; p.file = f; } else p.file = ""; });
    const errs = r.problems.filter(p => p.error); if (r.timeout && !errs.length) throw new Error(sp ? "Spark needed more than 30 seconds, so the free server stopped it. This happens when the server is busy. Try again in a minute. If it happens again, use less data, or run the program on your own computer." : "The program ran for more than 30 seconds, so it was stopped. It probably has a loop that never ends. Look at the condition of each loop: what makes it become false?");
    if (sp) r.text = r.text.split("\n").filter(l => !NOISE.test(l)).join("\n"); const parts = {}; r.text.split("\u0006").slice(1).forEach(x => { const i = x.indexOf("\u0007"); parts[+x.slice(0, i)] = x.slice(i + 1).replace(/^\n/, "").replace(/\n+$/, "").replace(/\u0002\n+/g, "\u0002\n"); });
    return { problems: r.problems, texts: jobs.map((_, i) => (parts[i] || "").slice(0, MAX)), build: r.build };
  }
  const HELP = [[/^not found: (value|type) /, "Scala does not know this name. Check the spelling and the capital letters. Was it created before this line, and inside the same curly brackets?"], [/^type mismatch/, "The value has a different type from the one that is needed here. “found” is what you gave, “required” is what Scala needs."], [/^reassignment to val/, "A val never changes. Use var if the value really must change."], [/is not a member of/, "This type has nothing with that name. Check the spelling, or look at what type the value has."], [/expected but/, "A sign is missing, or there is one too many. Count the brackets on this line and the line above."], [/unclosed string literal/, "A text was opened with a quote but not closed on the same line."], [/^match may not be exhaustive/, "One of the possible cases is missing. It is only a warning, so the program still runs."], [/^not enough arguments/, "The method needs more values than you gave it."], [/^too many arguments/, "You gave the method more values than it takes."], [/^overloaded method/, "The method exists, but not for values of these types."], [/^missing argument list/, "This is a method. Call it with round brackets and its values."], [/is already defined as/, "There is already something with this name here."]];
  const help = m => (HELP.find(h => h[0].test(m)) || [])[1];
  function problems(ps, c) { const b = el("div", "probs " + (c || "")); ps.slice(0, 4).forEach(p => { const x = el("p"); x.append(el("strong", "", `${p.file ? p.file + ", line" : "Line"} ${p.line}: `), p.message); const h = help(p.message); if (h) x.append(el("br"), h); b.append(x); }); return b; }
  function screen(con, text) {
    con.replaceChildren(); const re = /\u0001([^\u0002]*)\u0002|\u0003([\s\S]*?)(?:\u0004|$)|\u0005/g; let i = 0;
    for (const m of text.matchAll(re)) { con.append(text.slice(i, m.index)); i = m.index + m[0].length; if (m[1] != null) con.append(el("span", "typed", m[1])); else if (m[2] != null) con.append(el("span", "boom", m[2])); } con.append(text.slice(i));
    if (/HeapByteBuffer/.test(text)) con.append(el("span", "hint", "\nThis is a limit of the free server, not a mistake in your program. On that server, an RDD cannot shuffle pairs of plain texts and numbers. Use a DataFrame here, or run the program on your own computer."));
    if (!text) con.append(el("span", "hint", "The program finished without printing anything."));
  }
  function scalaLab(files, open, o = {}) {
    const lab = el("div", "lab"); let answers = [], tick = 0;
    const ed = editor(files, open, w => { if (w === "text" && o.onText) o.onText(); }), con = el("div", "con"), probs = el("div"), bar = el("div", "bar"); con.setAttribute("aria-live", "polite"); con.setAttribute("role", "region"); con.setAttribute("aria-label", "What the program prints"); con.tabIndex = 0;
    con.append(el("span", "hint", "Choose Run. What the program prints appears here."));
    const run = btn(o.runText || "Run", () => { answers = []; go(); }), reset = btn(o.resetText || "Undo my changes", () => { answers = []; ed.reset(); o.onReset && o.onReset(); probs.replaceChildren(); }, "alt");
    bar.append(run, reset); if (o.close) bar.append(btn("Close", o.close, "alt")); lab.append(ed.box, bar, probs, con);
    async function go() {
      const t = ++tick, main = mainOf(files[ed.cur]) || Object.values(files).map(mainOf).find(Boolean); probs.replaceChildren(); ed.mark({});
      if (!main) { con.replaceChildren(el("span", "boom", "There is no main method here, so Scala does not know where to start. A program needs an object with def main(args: Array[String]): Unit.")); return; }
      run.disabled = true; if (!answers.length) con.replaceChildren(el("span", "hint", Object.values(files).some(isSpark) ? "Spark is starting. The first time can take 20 to 30 seconds." : "Running. This usually takes a few seconds."));
      let r; try { r = await runScala(files, [{ call: `${main}.main(Array[String](${(o.args || []).map(lit).join(", ")}))`, type: answers }], x => con.replaceChildren(el("span", "hint", x))); } catch (e) { con.replaceChildren(el("span", "boom", e.message)); } run.disabled = false; if (!r || t !== tick) return;
      const errs = r.problems.filter(p => p.error), warns = r.problems.filter(p => !p.error && p.own);
      if (errs.length) { if (errs[0].file && errs[0].file !== ed.cur) ed.show(errs[0].file); con.replaceChildren(el("span", "hint", "The program did not run, because the compiler found a mistake. Fix the first one, then run it again.")); ed.mark({ err: errs.filter(p => !p.file || p.file === ed.cur).map(p => p.line) }); probs.append(problems(errs)); return; }
      if (warns.length) probs.append(problems(warns, "warn")); const text = r.texts[0], needs = text.includes("\u0005"); screen(con, text);
      if (needs) { const i = el("input"); i.type = "text"; i.setAttribute("aria-label", "Type your answer, then press Enter"); i.autocomplete = "off"; con.append(i, el("span", "hint", " type an answer, then press Enter")); i.addEventListener("keydown", e => { if (e.key === "Enter") { e.preventDefault(); answers.push(i.value); i.disabled = true; go(); } }); i.focus({ preventScroll: true }); con.scrollTop = con.scrollHeight; }
    }
    return { lab, bar, probs, con, run: () => run.click(), ed };
  }

  /* SQL: a real SQLite database in the page. */
  let SQL; const loadSql = () => SQL = SQL || new Promise((ok, no) => { const s = el("script"); s.src = base + "assets/sql/sql-wasm.js"; s.onload = () => initSqlJs({ locateFile: f => base + "assets/sql/" + f }).then(ok, no); s.onerror = () => no(new Error("The database could not be loaded.")); D.head.append(s); });
  const seed = () => fetch(base + "run/sql.json").then(r => r.json());
  const newDb = async (which, extra) => { const [S, d] = await Promise.all([loadSql(), seed()]), db = new S.Database(); if (d[which]) db.run(d[which]); if (extra) db.run(extra); return db; };
  /* Tests for SQL. The same steps run twice, in two new databases: once with the reader's statements and once with the model answer. */
  async function testSql(mine, model, which, extra, t) {
    const one = async sql => {
      const db = await newDb(which, extra), last = q => { const r = db.exec(q); return r.length ? r[r.length - 1] : { columns: [], values: [] }; }, x = { rows: [], cols: 0 };
      try {
        if (t.setup) db.run(t.setup);
        try { const r = last(sql.replace(/^\s*\..*$/gm, "")); if (t.again) db.run(sql.replace(/^\s*\..*$/gm, "")); x.rows = r.values; x.cols = r.columns.length; } catch (e) { x.err = e.message; }
        try { db.run("ROLLBACK"); x.open = true; } catch (e) { /* no open transaction: good */ }
        if (x.err) return x;
        try {
          if (t.setup2) db.run(t.setup2);
          if (t.after) { try { db.run(t.after); x.said = "accepted"; } catch (e) { if (!/constraint failed/.test(e.message)) throw e; x.said = "refused"; } }
          if (t.probe) { const r = last(t.probe); x.rows = r.values; x.cols = r.columns.length; delete x.said; }
          if (t.plan) { x.rows = last("EXPLAIN QUERY PLAN " + t.plan).values.map(r => [r[3]]); x.cols = 1; }
        } catch (e) { x.bad = e.message; }
        return x;
      } finally { db.close(); }
    };
    if (t.code) { const ok = new RegExp(t.code, "i").test(mine.replace(/--.*$/gm, "")); return { ok, want: t.want, got: ok ? "yes" : "not yet" }; }
    const a = await one(mine), b = await one(model), cell = c => c === null ? "NULL" : typeof c === "number" ? String(Math.round(c * 1e6) / 1e6) : String(c), text = x => x.said || (x.rows.length ? x.rows.slice(0, 6).map(r => r.map(cell).join(", ")).join("\n") + (x.rows.length > 6 ? `\n… ${x.rows.length} rows` : "") : "no rows");
    const want = text(b); if (a.err) return { ok: false, want, got: "(an error)", note: `The database says: ${a.err}.` }; if (a.bad) return { ok: false, want, got: "(an error)", note: `The test says: ${a.bad}.` };
    const A = a.rows.map(r => JSON.stringify(r.map(cell))), B = b.rows.map(r => JSON.stringify(r.map(cell))), sorted = x => [...x].sort().join("\n"), same = sorted(A) === sorted(B), ok = a.said === b.said && same && (!t.ordered || A.join("\n") === B.join("\n")); let note = "";
    if (!ok && a.open && !t.after) note = "Your transaction never ends, so its changes are lost. Add COMMIT."; else if (!ok && !a.said && !t.probe && !t.plan && a.rows.length && a.cols !== b.cols) note = `Your result has ${a.cols} column${a.cols === 1 ? "" : "s"}, and this task asks for ${b.cols}.`; else if (!ok && same && t.ordered) note = "The rows are right, but their order is not.";
    return { ok, want, got: text(a), note };
  }
  function sqlLab(text, which, o = {}) {
    const lab = el("div", "lab"), files = o.files || { "query.sql": text }, ed = editor(files, "query.sql", w => { if (w === "text" && o.onText) o.onText(); }), out = el("div"), seen = el("div"), bar = el("div", "bar"), pick = el("select"); let db; out.setAttribute("aria-live", "polite");
    [["shop", "Northwind Corner Shops: stores, products, sales"], ["claims", "Health claims: members, providers, claims"], ["empty", "An empty database"]].forEach(([v, t]) => { const p = el("option", "", t); p.value = v; pick.append(p); }); pick.value = which; pick.setAttribute("aria-label", "Database");
    const fresh = async () => { const x = await newDb(pick.value, o.extra); if (db) db.close(); db = x; };
    const table = r => { const w = el("div", "tbl"), t = el("table"), h = el("tr"); r.columns.forEach(c => h.append(el("th", "", c))); t.append(h); r.values.slice(0, 100).forEach(v => { const x = el("tr"); v.forEach(c => x.append(el("td", c === null ? "null" : "", c === null ? "NULL" : String(c)))); t.append(x); }); w.tabIndex = 0; w.append(t); return w; };
    async function run() { out.replaceChildren(el("p", "small", "Working…")); try { if (!db || o.fresh) await fresh(); out.replaceChildren(); const q = files["query.sql"]; if (/^\s*\./m.test(q)) { out.append(note("Lines that start with a dot, such as .tables, belong to the sqlite3 program. This box understands SQL only.")); } const before = db.exec("SELECT total_changes()")[0].values[0][0]; const r = db.exec(q.replace(/^\s*\..*$/gm, "")); r.forEach(x => out.append(table(x), el("p", "small", x.values.length + (x.values.length === 1 ? " row" : " rows")))); const ch = db.exec("SELECT total_changes()")[0].values[0][0] - before; if (ch) out.append(note(`${ch} row${ch === 1 ? "" : "s"} added, changed or deleted.`)); if (!r.length && !ch) out.append(note("Done. No rows to show.")); } catch (e) { out.append(note("The database says: " + e.message, 1)); } }
    const note = (t, bad) => { const p = el("div", "probs" + (bad ? "" : " warn")); p.append(el("p", "", t)); return p; };
    pick.onchange = async () => { await fresh(); out.replaceChildren(note("You now have a fresh copy of this database.")); }; if (o.fresh) {
      const look = btn("Look at the tables", async () => { if (look.textContent !== "Look at the tables") { look.textContent = "Look at the tables"; seen.replaceChildren(); return; } const x = await newDb(which, o.extra), names = (x.exec("SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY rowid")[0] || { values: [] }).values; seen.replaceChildren(); names.forEach(([n]) => { const r = x.exec(`SELECT * FROM "${n}"`)[0]; seen.append(el("p", "small", n)); if (r) seen.append(table(r)); }); x.close(); if (!names.length) seen.append(note("This database is empty. It has no tables yet.")); look.textContent = "Hide the tables"; }, "alt");
      bar.append(btn("Run it", run, "alt"), look, btn("Start again", () => { ed.reset(); out.replaceChildren(); o.onReset && o.onReset(); }, "alt"));
    } else bar.append(btn("Run", run), pick, btn("Put the data back", async () => { await fresh(); out.replaceChildren(note("The data is back to how it started.")); }, "alt")); if (o.close) bar.append(btn("Close", o.close, "alt"));
    if (o.examples) { const ex = el("div", "bar"); ex.append("Examples:"); o.examples.forEach(([t, q, w]) => ex.append(btn(t, () => { files["query.sql"] = q; ed.show("query.sql"); if (w && pick.value !== w) { pick.value = w; fresh().then(run); } else run(); }, "alt"))); lab.append(ex); }
    lab.append(ed.box, bar, seen, out); return { lab, run, ed, bar, out };
  }
  function statements(text, a, b) { const L = text.split("\n"); let s = a - 1, e = b - 1; while (s > 0 && !/;\s*(--.*)?$/.test(L[s - 1])) s--; while (e < L.length - 1 && !/;\s*(--.*)?$/.test(L[e])) e++; return L.slice(s, e + 1).join("\n").trim(); }


  window.LAB = { base, el, btn, scalaLab, runScala, mainOf, problems, help, testSql, sqlLab, paint, lit };
  D.addEventListener("click", async e => {
    const b = e.target.closest("[data-act]"); if (!b) return; const fig = b.closest("figure.code"), act = b.dataset.act, path = fig.dataset.path;
    if (act === "copy") { const t = [...fig.querySelectorAll(".l")].map(l => l.textContent).join(""); try { await navigator.clipboard.writeText(t); b.textContent = "Copied"; } catch (x) { b.textContent = "Select the code to copy it"; } setTimeout(() => b.textContent = "Copy", 1800); return; }
    const old = fig.nextElementSibling && fig.nextElementSibling.classList.contains("lab") ? fig.nextElementSibling : null; if (old) { old.go ? old.go() : old.scrollIntoView({ block: "nearest" }); return; }
    b.disabled = true; try {
      const t = await whole(path); let L; const close = () => { L.lab.remove(); b.focus(); };
      if (act === "run") { L = scalaLab({ [path.split("/").pop().replace(/\.txt$/, "")]: t }, null, { close }); L.lab.go = L.run; fig.after(L.lab); L.run(); }
      else { L = sqlLab(statements(t, +fig.dataset.from, +fig.dataset.to), fig.dataset.db || "shop", { close }); fig.after(L.lab); L.run(); }
      L.lab.scrollIntoView({ block: "nearest" });
    } catch (x) { const p = el("p", "small", "This could not be loaded. Please check your connection and try again."); fig.after(p); setTimeout(() => p.remove(), 5000); } b.disabled = false;
  });
  const whole = p => fetch(`${base}run/files/${p}.txt`).then(r => { if (!r.ok) throw 0; return r.text(); });
})();
