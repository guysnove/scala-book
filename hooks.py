"""Small helpers that MkDocs runs while it builds the book.
In the pages you will find marks such as {{code 05/collections-fp/src/main/scala/Lists.scala 1-13}}. This file turns them into code boxes,
pictures, quizzes and lesson lists. The code itself always comes from the "code" folder, so the book and the code cannot disagree."""
import html, json, re, shutil
from functools import lru_cache
from pathlib import Path
from urllib.parse import urlparse
import yaml
from pygments import lexers, token as T

ROOT = Path(__file__).parent
CODE = ROOT / "code"
esc = html.escape
S = {}
PARTS = [("Scala from zero", 1, 7), ("Apache Spark", 8, 13), ("Data engineering", 14, 20), ("Performance and streaming", 21, 24), ("Production", 25, 29), ("Capstone", 30, 30)]
KIND = [(T.Comment, "c"), (T.Keyword, "k"), (T.Name.Tag, "k"), (T.Name.Attribute, "a"), (T.Literal.String, "s"), (T.Literal.Number, "n"), (T.Name.Class, "t"), (T.Name.Function, "f"), (T.Name.Builtin, "f")]
LEXER = {".scala": "scala", ".sbt": "scala", ".json": "json", ".sql": "sql", ".xml": "xml", ".yml": "yaml", ".conf": "ini", ".sh": "bash", ".properties": "ini", ".py": "python", ".tf": "terraform", ".hcl": "terraform", ".diff": "diff"}


def load(name):
    return yaml.safe_load((ROOT / "data" / name).read_text(encoding="utf-8"))


@lru_cache(None)
def lines(path):
    """The lines of one code file, with colours."""
    p = CODE / path
    text = p.read_text(encoding="utf-8-sig").replace("\r", "")
    lex = lexers.get_lexer_by_name(LEXER.get(".scala" if p.name.endswith(".scala.txt") else p.suffix, "text"), stripnl=False, ensurenl=False)
    out = [""]
    for kind, value in lex.get_tokens(text):
        cls = next((c for t, c in KIND if kind in t), "")
        for i, part in enumerate(value.split("\n")):
            if i: out.append("")
            if part: out[-1] += f'<i class="{cls}">{esc(part)}</i>' if cls else esc(part)
    return out


def lab(path):
    """Can the reader run this file on the page? "run" for Scala programs, "sql" for queries."""
    return "run" if path in S["runs"] else "sql" if path in S["sqlruns"] else ""


def code(arg):
    path, _, span = arg.strip().rpartition(" ")
    a, b = (int(x) for x in span.split("-"))
    ls = lines(path); whole = a == 1 and b >= len([x for x in ls if x]) - 1
    kind = lab(path); S["used"].add(path)
    body = "".join(f'<span class="l" data-n="{n}">{ls[n-1]}\n</span>' for n in range(a, min(b, len(ls)) + 1))
    shown = re.sub(r"\.scala\.txt$", ".scala", path.split("/", 1)[1]) if not path.startswith("spark/") else path.split("/")[-1]
    btn = {"run": '<button type="button" data-act="run">Run this program</button>', "sql": '<button type="button" data-act="sql">Try it in the SQL box</button>'}.get(kind, "")
    db = f' data-db="{S["sqlruns"][path]}"' if kind == "sql" else ""
    where = "" if whole else f'<span class="span">lines {a} to {b}</span>'
    return (f'<figure class="code" data-path="{esc(path)}"{db} data-from="{a}" data-to="{b}"><figcaption><span class="path">{esc(shown)}</span>{where}'
            f'<button type="button" class="copy" data-act="copy">Copy</button></figcaption><pre tabindex="0" style="--w:{len(str(b))}"><code>{body}</code></pre>' + (f'<div class="acts">{btn}</div>' if btn else "") + "</figure>")


def spark(arg):
    """A small Spark program that the reader can run on the page, with what it printed."""
    where, text = (x.strip() for x in arg.split("|", 1)); n = len((CODE / f"spark/{where}.scala").read_text(encoding="utf-8").splitlines())
    return (f'<section class="tryspark"><p><strong>Run Spark on this page.</strong> {inline(text)}</p>{code(f"spark/{where}.scala 1-{n}")}{output("spark-" + where.split("/")[1])}'
            '<p class="small">This is real Spark, on a free server of the Scala Center. The first start can take 20 to 30 seconds. After that, change the program and run it again.</p></section>')


def output(arg):
    """What a program or a command really printed."""
    o = S["outputs"][arg.strip()]; cmd = o.get("cmd", "")
    head = f'<div class="cmd">{esc(cmd)}</div>' if cmd else ""
    return f'<figure class="out{" bad" if o.get("bad") else ""}"><figcaption>{esc(o.get("label") or ("What the terminal shows" if cmd else "What the program prints"))}</figcaption>{head}<pre tabindex="0">{esc(o["text"].rstrip())}</pre></figure>'


def wrap_(t, n):
    out = [""]
    for w in t.split():
        if out[-1] and len(out[-1]) + len(w) + 1 > n: out.append(w)
        else: out[-1] = (out[-1] + " " + w).strip()
    return out


def diagram(arg):
    """A drawing made from data/diagrams.yml: rows of boxes, and arrows between them. A chain is a simple row of steps."""
    d = S["diagrams"][arg.strip()]
    if "chain" in d:
        P = [(x.split("|") + ["", ""])[:3] for x in d["chain"]]; li = "".join(f'<li{" class=" + c.strip() if c else ""}><strong>{inline(a.strip())}</strong>{"<span>" + inline(b.strip()) + "</span>" if b else ""}</li>' for a, b, c in P)
        return f'<ol class="chain{" long" if len(d["chain"]) > 4 else ""}{" loop" if d.get("loop") else ""}">{li}</ol>'
    W, gap, vgap = d.get("width", 760), d.get("gap", 46), d.get("vgap", 52); pos, y, out, defs = {}, 14, [], []
    ids = [[x.split("|")[0].strip() for x in r] for r in d["rows"]]
    for e in d.get("edges", []):
        m = re.match(r"(\w+)<?[>-](\w+)(?::(.*))?$", str(e))
        if m[3] and any(m[1] in r and m[2] in r for r in ids): gap = max(gap, len(m[3].strip()) * 6.9 + 30)
    for row in d["rows"]:
        cells = [[p.strip() for p in x.split("|")] for x in row]; n = len(cells); bw = min(d.get("box", 210), (W - 8 - gap * (n - 1)) / n); chars = max(9, int(bw / 7.6)); T = []
        for c in cells: T.append(([], []) if c[0] == "-" else ((wrap_(c[1], int(chars * .93)), wrap_(c[2], chars) if len(c) > 2 else [])))
        h = max(16 + 18 * len(a) + 16 * len(b) for a, b in T) if n else 0; x = (W - bw * n - gap * (n - 1)) / 2
        for c, (a, b) in zip(cells, T):
            if c[0] == "-": x += bw + gap; continue
            pos[c[0]] = (x, y, bw, h); cls = c[3] if len(c) > 3 else ""; ty = y + (h - 18 * len(a) - 16 * len(b)) / 2 + 13
            txt = "".join(f'<text x="{x + bw / 2:.0f}" y="{ty + 18 * k:.0f}" class="h">{esc(l)}</text>' for k, l in enumerate(a)) + "".join(f'<text x="{x + bw / 2:.0f}" y="{ty + 18 * len(a) + 16 * k - 1:.0f}">{esc(l)}</text>' for k, l in enumerate(b))
            out.append(f'<g class="{cls}"><rect x="{x:.0f}" y="{y}" width="{bw:.0f}" height="{h}" rx="5"/>{txt}</g>'); x += bw + gap
        y += h + vgap
    lines_ = []
    for e in d.get("edges", []):
        m = re.match(r"(\w+)(<?[>-])(\w+)(?::(.*))?$", str(e)); a, k, b, lab_ = pos[m[1]], m[2], pos[m[3]], (m[4] or "").strip()
        if abs(a[1] - b[1]) < 2:
            r = b[0] > a[0]; p = (a[0] + a[2] if r else a[0], a[1] + a[3] / 2, b[0] if r else b[0] + b[2], b[1] + b[3] / 2); path = f"M{p[0]:.0f} {p[1]:.0f}L{p[2]:.0f} {p[3]:.0f}"
        else:
            r = b[1] > a[1]; p = (a[0] + a[2] / 2, a[1] + a[3] if r else a[1], b[0] + b[2] / 2, b[1] if r else b[1] + b[3]); my = (p[1] + p[3]) / 2; path = f"M{p[0]:.0f} {p[1]:.0f}C{p[0]:.0f} {my:.0f} {p[2]:.0f} {my:.0f} {p[2]:.0f} {p[3]:.0f}"
        lines_.append(f'<path d="{path}"{"" if k == "-" else " marker-end=" + chr(34) + "url(#tip)" + chr(34)}{" marker-start=" + chr(34) + "url(#tip)" + chr(34) if k == "<>" else ""}/>')
        if lab_:
            lx, ly = (p[0] + p[2]) / 2, (p[1] + p[3]) / 2 - (9 if abs(a[1] - b[1]) < 2 else 0); w = len(lab_) * 6.9 + 8
            out.append(f'<rect class="lb" x="{lx - w / 2:.0f}" y="{ly - 9:.0f}" width="{w:.0f}" height="17"/><text class="lt" x="{lx:.0f}" y="{ly + 4:.0f}">{esc(lab_)}</text>')
    H = y - vgap + 14; alt = esc(d["alt"], True)
    return (f'<figure class="dia"><div class="roll" tabindex="0" role="region" aria-label="Diagram"><svg viewBox="0 0 {W} {H:.0f}" style="min-width:{int(W * .8)}px" role="img" aria-label="{alt}"><defs><marker id="tip" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto-start-reverse"><path d="M0 0L10 5L0 10z"/></marker></defs>'
            f'{"".join(lines_)}{"".join(out)}</svg></div><details class="words"><summary>This diagram in words</summary><p>{inline(d["alt"])}</p></details></figure>')


def picture(arg, up):
    i, _, alt = arg.partition("|"); i = i.strip(); w, h = S["pictures"][i]
    return f'<figure class="pic"><img src="{up}assets/pic/{i[:2]}/{i}.webp" width="{w}" height="{h}" loading="lazy" alt="{esc(alt.strip(), True)}"></figure>'


def video(n):
    v = (S["videos"].get(n) or "").strip()
    return v if urlparse(v).scheme in ("http", "https") else ""


def lessons(n, up):
    b = S["book"][n]; rows = "".join(f'<li><a href="{f[:-3]}/"><strong>{esc(t)}</strong> <span>about {m} minutes to read</span></a></li>' for f, t, m in b["lessons"])
    extra = f'<li><a href="practice/"><strong>Practice</strong> <span>exercises with answers</span></a></li><li><a href="quiz/"><strong>Quiz and summary</strong> <span>check what you remember</span></a></li>'
    v = video(n); watch = f'<p><a class="btn alt" href="{esc(v, True)}">Watch the video lesson</a></p>' if v else ""
    grows = S["taskflow"].get(n)
    tf = f'<div class="grows"><h2 id="projects">The projects after this chapter</h2><p>{esc(grows["now"])}</p><p><a href="{up}projects/#ch{n}">See how the four projects grow</a></p></div>' if grows else ""
    return f'<h2 id="lessons">Lessons</h2><ol class="lessons" data-chapter="{n}">{rows}</ol><ul class="lessons more">{extra}</ul>{watch}<p><a href="{up}learning-graph/#ch-{n}">See the ideas of this chapter on the learning graph</a></p>{tf}'


def quiz(n):
    out = [f'<div class="quiz" data-chapter="{n}">']
    for k, q in enumerate(S["quizzes"][n], 1):
        read = f' data-read="{q["read"][0][:-3]}/" data-title="{esc(q["read"][1], True)}"' if q.get("read") else ""
        code_ = f'<pre>{esc(q["code"])}</pre>' if q.get("code") else ""
        if "options" in q:
            opts = "".join(f'<label><input type="radio" name="q{k}"{" data-right" if i == q["right"] else ""}><span>{inline(o)}</span></label>' for i, o in enumerate(q["options"]))
            out.append(f'<fieldset data-q="{n}-{k}"{read}><legend>{k}. {inline(q["question"])}</legend>{code_}{opts}<div class="why" aria-live="polite" hidden data-why="{esc(inline(q.get("why", "")), True)}"></div></fieldset>')
        else:
            out.append(f'<fieldset data-q="{n}-{k}" class="open"{read}><legend>{k}. {inline(q["question"])}</legend>{code_}<details><summary>Show the answer</summary><p>{inline(q["answer"])}</p><p class="self">Did you know it? <button type="button" data-know="ok">Yes</button> <button type="button" data-know="miss">Not yet</button></p></details></fieldset>')
    return "".join(out) + "</div>"


def ask(arg):
    """Questions inside a lesson. The answer appears as soon as the reader chooses."""
    out = []
    for k, q in enumerate(S["questions"][arg.strip()], 1):
        short = " short" if max(len(o) for o in q["options"]) < 26 else ""
        opts = "".join(f'<label><input type="radio" name="{arg}-{k}"{" data-right" if i == q["right"] else ""}><span>{inline(o)}</span></label>' for i, o in enumerate(q["options"]))
        out.append(f'<fieldset class="ask{short}"><legend>{k}. {inline(q["question"])}</legend>{small(q["code"]) if "code" in q else ""}<div class="opts">{opts}</div><div class="why" aria-live="polite" hidden data-why="{esc(inline(q["why"]), True)}"></div></fieldset>')
    return f'<div class="quiz">{"".join(out)}</div>'


def small(c):
    return f'<pre class="askcode"><code>{esc(c)}</code></pre>'


def exercise(arg):
    """An exercise that checks the reader's program."""
    i = arg.strip(); x = S["exercises"][i]
    read = lambda v: (ROOT / "data/exercises" / v[1:]).read_text(encoding="utf-8") if v.startswith("@") else v
    files = lambda c: {k: read(v).rstrip() + "\n" for k, v in (c if isinstance(c, dict) else {"query.sql" if x.get("sql") else "Main.scala": c}).items()}
    data = {**({"sql": x["sql"], "extra": x.get("extra", "")} if x.get("sql") else {}), "start": files(x["start"]), "hints": [inline(h) for h in x["hints"]], "model": files(x["model"]), "tests": [{**t, "hint": inline(t.get("hint", ""))} for t in x["tests"]]}
    return (f'<section class="exercise" id="{i}" data-id="{i}"><h4>{esc(x["title"])}</h4><p>{inline(x["task"])}</p><noscript>This part needs JavaScript.</noscript>'
            f'<script type="application/json">{json.dumps(data, ensure_ascii=False).replace("<", chr(92) + "u003c")}</script></section>')


def inline(t):
    t = esc(t, False); t = re.sub(r"(`+)(.+?)\1", lambda m: f"<code>{m[2].strip()}</code>", t); return re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", t)


def contents(up):
    out = []
    for p, a, b in PARTS:
        out.append(f'<section><h3>{esc(p)}</h3><ol start="{a}">' + "".join(f'<li><a data-ch="{k}" href="{up}chapters/ch{k:02d}/">{esc(S["book"][k]["title"])}</a></li>' if S["book"][k]["lessons"] else f'<li class="later">{esc(S["book"][k]["title"])}</li>' for k in range(a, b + 1)) + "</ol></section>")
    later = "" if all(b["lessons"] for b in S["book"].values()) else '<p class="small">The chapters without a link are still being written.</p>'
    return '<div class="contents">' + "".join(out) + "</div>" + later


def taskflow():
    out = []
    for n, g in sorted(S["taskflow"].items()):
        new = "".join(f"<li>{esc(x)}</li>" for x in g["new"])
        out.append(f'<li id="ch{n}" value="{n}"><h2><a href="../chapters/ch{n:02d}/">Chapter {n}: {esc(S["book"][n]["title"])}</a></h2><p>{esc(g["now"])}</p><ul>{new}</ul></li>')
    return '<ol class="grow">' + "".join(out) + "</ol>"


def glossary():
    rows = [f'<div id="{w["id"]}"><dt>{esc(w["name"])}</dt><dd>{inline(w["meaning"])} <a href="../chapters/ch{w["chapter"]:02d}/">Chapter {w["chapter"]}</a></dd></div>' for w in sorted(S["words"], key=lambda w: re.sub(r"\W", "", w["name"].lower()))]
    return '<dl class="gloss">' + "".join(rows) + "</dl>"


def words_of(n):
    rows = "".join(f'<tr><td><strong>{esc(w["name"])}</strong></td><td>{inline(w["meaning"])}</td></tr>' for w in S["words"] if w["chapter"] == n)
    return f'<h2 id="words">Words to know</h2><table><thead><tr><th>Word</th><th>Meaning</th></tr></thead><tbody>{rows}</tbody></table>' if rows else ""


def learning_graph():
    """The ideas of the book from data/learning-graph.txt, in the format of Dan McCreary's learning graphs."""
    groups, nodes, group = {}, {}, ""
    for l in (ROOT / "data/learning-graph.txt").read_text(encoding="utf-8").split("\n"):
        if not l.strip() or l.startswith("#"): continue
        if l.startswith("@"): group, name = [x.strip() for x in l[1:].split("|")]; groups[group] = name; continue
        key, label, place, needs = [x.strip() for x in l.split("|")]; ch, le = map(int, place.split("/"))
        if key in nodes or le > len(S["book"][ch]["lessons"]): raise ValueError(f"learning-graph.txt: look at the idea {key}")
        for x in needs.split():
            if x not in nodes: raise ValueError(f"learning-graph.txt: {key} needs {x}, but {x} is not in a line above it")
        nodes[key] = {"id": len(nodes) + 1, "key": key, "label": label, "group": group, "chapter": ch, "lesson": le, "needs": needs.split(), "cis": 1}
    # The Concept Impact Score (Dan McCreary): 1, plus the scores of all ideas that need this one directly.
    for v in reversed(nodes.values()):
        for x in v["needs"]: nodes[x]["cis"] += v["cis"]
    return groups, nodes


COLORS = ["SteelBlue", "Teal", "DimGray", "MediumPurple", "DarkOrchid", "Indigo", "Coral", "HotPink", "Gold", "DodgerBlue", "LimeGreen", "DarkGoldenrod", "OliveDrab", "Crimson", "Tomato", "SlateBlue", "Sienna"]


def graph_files(site):
    groups, nodes = learning_graph(); d = site / "learning-graph"; d.mkdir(parents=True, exist_ok=True); num = lambda k: nodes[k]["id"]
    (d / "learning-graph.json").write_text(json.dumps({
        "metadata": {"title": "Scala, Spark and Data Engineering: From Zero to a Real Data Platform", "description": "The ideas of a free interactive book, and what to learn before each one.", "creator": "Guysnove", "version": "1.0", "format": "Learning Graph JSON v1.0",
                     "schema": "https://raw.githubusercontent.com/dmccreary/learning-graphs/refs/heads/main/src/schema/learning-graph-schema.json", "license": "CC BY-NC-SA 4.0 DEED"},
        "groups": {g: {"classifierName": n, "color": COLORS[i]} for i, (g, n) in enumerate(groups.items())},
        "nodes": [{k: v[k] for k in ("id", "label", "group", "cis", "chapter", "lesson")} for v in nodes.values()],
        "edges": [{"from": v["id"], "to": num(x)} for v in nodes.values() for x in v["needs"]]}, ensure_ascii=False, indent=1), encoding="utf-8")
    rows = [f'{v["id"]},"{v["label"]}",{"|".join(str(num(x)) for x in v["needs"])},{v["group"]}' for v in nodes.values()]
    (d / "learning-graph.csv").write_text("ConceptID,ConceptLabel,Dependencies,TaxonomyID\n" + "\n".join(rows) + "\n", encoding="utf-8")


def graph(up):
    """All ideas, one column for each chapter. graph.js adds the search, the lines and the steps."""
    groups, nodes = learning_graph(); color = dict(zip(groups, COLORS)); out = []
    for ch, b in sorted(S["book"].items()):
        lis = "".join(f'<li><a href="{up}chapters/ch{ch:02d}/{b["lessons"][v["lesson"] - 1][0][:-3]}/" data-id="{v["id"]}" data-group="{v["group"]}" data-lesson="{v["lesson"]}" data-needs="{" ".join(str(nodes[x]["id"]) for x in v["needs"])}" data-cis="{v["cis"]}"><i style="background:{color[v["group"]]}"></i>{esc(v["label"])}</a></li>' for v in sorted((v for v in nodes.values() if v["chapter"] == ch), key=lambda v: (v["lesson"], v["id"])))
        out.append(f'<section id="ch-{ch}" data-ch="{ch}"><h3><b>{ch}</b> {esc(b["title"])}</h3><ul>{lis}</ul></section>')
    legend = "".join(f'<li><label><input type="checkbox" checked value="{g}"><i style="background:{color[g]}"></i>{esc(n)} <span>({sum(v["group"] == g for v in nodes.values())})</span></label></li>' for g, n in groups.items())
    return f'<div id="graph" data-count="{len(nodes)}"><div class="pick"></div><div class="idea" aria-live="polite"></div><h2 id="all">All {len(nodes)} ideas</h2><p>Each column is a chapter. Select an idea to see what it needs, and what needs it.</p><details class="legend"><summary>Colors: choose the subjects to show</summary><ul>{legend}</ul></details><div class="map" tabindex="0" role="region" aria-label="All ideas, one column for each chapter"><div class="cols">{"".join(out)}</div></div></div>'


def on_pre_build(config):
    book = json.loads((ROOT / "data/book.json").read_text(encoding="utf-8"))
    S.update(book={int(k): v for k, v in book.items()}, pictures=json.loads((ROOT / "data/pictures.json").read_text()), runs=set(load("programs.yml") or []), sqlruns=load("sqlruns.yml") or {}, diagrams=load("diagrams.yml") or {}, outputs=json.loads((ROOT / "data/outputs.json").read_text(encoding="utf-8")),
             videos=load("videos.yml"), quizzes=load("quizzes.yml"), taskflow=load("taskflow.yml"), words=load("glossary.yml"), exercises=load("exercises.yml"), questions=load("questions.yml"), used=set())
    js = "/* Made automatically by hooks.py. */\nwindow.CHAPTERS=" + json.dumps({n: b["title"] for n, b in S["book"].items()}, ensure_ascii=False) + ";\nwindow.LESSONS=" + json.dumps({n: [[f[:-3], t] for f, t, m in b["lessons"]] for n, b in S["book"].items()}, ensure_ascii=False) + ";\nwindow.QCOUNT=" + json.dumps({n: len(q) for n, q in S["quizzes"].items()}) + ";\nwindow.QTEXT=" + json.dumps({f"{n}-{k}": q["question"] for n, qs in S["quizzes"].items() for k, q in enumerate(qs, 1)}, ensure_ascii=False) + ";\nwindow.WORDS=" + json.dumps({w["id"]: [w["name"], w["meaning"], w["chapter"]] for w in S["words"]}, ensure_ascii=False) + ";\n"
    out = ROOT / "docs/assets/js/data.js"
    if not out.exists() or out.read_text(encoding="utf-8") != js: out.write_text(js, encoding="utf-8")


def sqlbox_(arg):
    """A small database on the page. The mark may name the database and a first query; ⏎ stands for a new line."""
    if not arg: return '<section class="sqlbox"><noscript>This part needs JavaScript.</noscript></section>'
    db, _, q = arg.partition("|"); q = re.sub(r" ?⏎ ?", "\n", q.strip())
    return f'<section class="sqlbox one" data-db="{db.strip()}" data-sql="{esc(q, True)}"><h3>Try it yourself</h3><noscript>This part needs JavaScript.</noscript></section>'


MARK = re.compile(r"^\{\{(code|output|spark|diagram|picture|lessons|quiz|ask|exercise|sim|sqlbox|words|contents|taskflow|glossary|graph)(?: (.*?))?\}\}$", re.M)


def tidy(md, n):
    """Link every "Chapter N" that points back to an earlier chapter."""
    out, code_ = [], False
    for l in md.split("\n"):
        if re.match(r"\s*(```|~~~)", l): code_ = not code_
        elif not code_:
            if n and not l.startswith(("{{", "<", "    ")):
                l = re.sub(r"(`[^`]*`|\[[^\]]*\]\([^)]*\))|\bChapter (\d+)(?!\d)", lambda m: m[0] if m[1] or not 0 < int(m[2]) < n else f"[Chapter {m[2]}](../ch{int(m[2]):02d}/index.md){{ .back }}", l)
        out.append(l)
    return "\n".join(out)


def on_page_markdown(md, page, config, files):
    page.slots = []
    up = "../" * page.url.count("/")
    n = page.meta.get("chapter")

    def one(m):
        kind, arg = m[1], m[2] or ""
        h = {"code": lambda: code(arg), "spark": lambda: spark(arg), "output": lambda: output(arg), "diagram": lambda: diagram(arg), "picture": lambda: picture(arg, up), "lessons": lambda: lessons(n, up), "quiz": lambda: quiz(n), "ask": lambda: ask(arg), "exercise": lambda: exercise(arg),
             "sim": lambda: f'<section class="sim" data-sim="{arg}"><noscript>This part needs JavaScript.</noscript></section>', "sqlbox": lambda: sqlbox_(arg),
             "words": lambda: words_of(n), "contents": lambda: contents(up), "taskflow": taskflow, "glossary": glossary, "graph": lambda: graph(up)}[kind]()
        page.slots.append(h)
        return f'\n<div class="slot-{len(page.slots) - 1}"></div>\n'
    return MARK.sub(one, tidy(md, n))


def on_page_content(out, page, config, files):
    out = re.sub(r'<div class="slot-(\d+)"></div>', lambda m: page.slots[int(m[1])], out)
    n, k = page.meta.get("chapter"), page.meta.get("lesson")
    if n and k: out = f'<p class="where"><a href="../">Chapter {n}: {esc(S["book"][n]["title"])}</a>, lesson {k} of {len(S["book"][n]["lessons"])}</p>' + out
    v = video(n) if n else ""
    return f'<div class="page" data-chapter="{n or ""}" data-lesson="{"" if k is None else k}" data-video="{esc(v, True)}">{out}</div>'


def on_post_build(config):
    """Write the programs and the data that the labs load."""
    site = Path(config["site_dir"]); graph_files(site)
    for p in S["used"]:
        if lab(p):
            out = site / "run/files" / f"{p}.txt"; out.parent.mkdir(parents=True, exist_ok=True); out.write_text((CODE / p).read_text(encoding="utf-8-sig").replace("\r", ""), encoding="utf-8")
    (site / "run").mkdir(exist_ok=True)
    (site / "run/sql.json").write_text(json.dumps({**{f.stem: f.read_text(encoding="utf-8") for f in (ROOT / "data/sql").glob("*.sql")}, "empty": ""}), encoding="utf-8")
