"""Связи и раскладка книги квестов. Источник правды: DefaultQuests.json (quests.py и texts.py устарели).

  python3 quest_links.py check            проверка: циклы, лишние связи, подписи «Откроется после»
  python3 quest_links.py layout 3 4 …     разложить главы заново (lineID) и обновить подписи
"""
import json, math, random, re, sys, os

F = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../overrides/config/betterquesting/DefaultQuests.json")
PAD, STEP_X, STEP_Y = 640, 96, 44


class Book:
    def __init__(self, path=F):
        self.path = path
        self.d = json.load(open(path, encoding="utf-8"))
        self.q = {x["questID:3"]: x for x in self.d["questDatabase:9"].values()}
        self.lines = {x["lineID:3"]: x for x in self.d["questLines:9"].values()}

    def p(self, i): return self.q[i]["properties:10"]["betterquesting:10"]
    def name(self, i): return re.sub("§.", "", self.p(i)["name:8"])
    def lname(self, l): return re.sub("§.", "", self.lines[l]["properties:10"]["betterquesting:10"]["name:8"])
    def deps(self, i): return self.q[i].get("preRequisites:11", [])
    def is_or(self, i): return self.p(i)["questlogic:8"] == "OR"
    def members(self, l): return {e["id:3"]: e for e in self.lines[l]["quests:9"].values()}
    def homes(self, i): return [l for l in self.lines if i in self.members(l)]

    def set(self, i, deps, logic="AND"):
        self.q[i]["preRequisites:11"] = list(deps)
        self.p(i)["questlogic:8"] = logic

    def sure(self, i, memo=None):
        """Квесты, которые наверняка пройдены, когда открылся i."""
        memo = {} if memo is None else memo
        if i not in memo:
            memo[i] = set()
            s = [{x} | self.sure(x, memo) for x in self.deps(i)]
            memo[i] = (set.intersection(*s) if self.is_or(i) else set.union(*s)) if s else set()
        return memo[i]

    def reduce(self):
        """Убрать связь, которая и так следует из другой."""
        for i in self.q:
            ds = self.deps(i)
            if self.is_or(i) or len(ds) < 2: continue
            keep = [a for a in ds if not any(a in self.sure(b) for b in ds if b != a)]
            home = set(self.homes(i))
            if keep != ds and (any(home & set(self.homes(a)) for a in keep) or not any(home & set(self.homes(a)) for a in ds)):
                self.q[i]["preRequisites:11"] = keep

    def captions(self):
        for i in self.q:
            home = set(self.homes(i))
            ext = [a for a in self.deps(i) if not home & set(self.homes(a))]
            t = re.sub(r"\n\n§8Откроется после: [^\n]*", "", self.p(i)["desc:8"])
            if ext:
                w = " или " if self.is_or(i) else ", "
                t += "\n\n§8Откроется после: " + w.join(f"«{self.name(a)}» ({self.lname(self.homes(a)[0])})" for a in ext) + "§r"
            self.p(i)["desc:8"] = t

    def check(self):
        bad = 0
        state = {}
        def walk(i, path):
            nonlocal bad
            if state.get(i) == 1: print("цикл", path); bad += 1; return
            if state.get(i) == 2: return
            state[i] = 1
            for a in self.deps(i): walk(a, path + [a])
            state[i] = 2
        for i in self.q:
            walk(i, [i])
            for a in self.deps(i):
                if a not in self.q: print("нет квеста", a, "для", i); bad += 1
            if not self.homes(i): print("квест вне глав", i); bad += 1
        return bad

    def layout(self, l, steps=60000):
        m = self.members(l)
        par = {i: [a for a in self.deps(i) if a in m] for i in m}
        col = {}
        def depth(i):
            if i not in col: col[i] = max([depth(a) + 1 for a in par[i]] or [0])
            return col[i]
        for i in m: depth(i)
        # начало побочной цепочки без родителя в главе ставим вплотную перед её продолжением
        for i in m:
            kids = [k for k in m if i in par[k]]
            if not par[i] and kids and not self.p(i)["ismain:1"]: col[i] = max(0, min(col[k] for k in kids) - 1)
        edges = [(a, i) for i in m for a in par[i]]
        inc = {i: [e for e in edges if i in e] for i in m}
        main = {i for i in m if self.p(i)["ismain:1"]}
        bycol = {}
        for i in m: bycol.setdefault(col[i], []).append(i)
        best = None
        H = max(3, max(len(v) for v in bycol.values()) // 2 + 2)
        for seed in range(4):
            rnd = random.Random(seed)
            row = {}
            for c, v in bycol.items():
                v = sorted(v, key=lambda i: (i not in main, i))
                for n, i in enumerate(v): row[i] = (n + 1) // 2 * (1 if n % 2 else -1)
            def o(a, b, c): return (b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0])
            def pt(i): return (col[i] * 2, row[i])
            def cross(e, f):
                if len({*e, *f}) < 4: return 0
                A, B, C, D = pt(e[0]), pt(e[1]), pt(f[0]), pt(f[1])
                return 1 if o(A, B, C)*o(A, B, D) < 0 and o(C, D, A)*o(C, D, B) < 0 else 0
            def through(e, i):
                """Линия проходит под чужим значком."""
                if i in e or not col[e[0]] < col[i] < col[e[1]]: return 0
                t = (col[i]-col[e[0]]) / (col[e[1]]-col[e[0]])
                return 1 if abs(row[e[0]] + t*(row[e[1]]-row[e[0]]) - row[i]) < 0.6 else 0
            def cost(ids):
                es = {e for i in ids for e in inc[i]}
                c = 0.0
                for e in es:
                    c += 0.35 * abs(row[e[0]]-row[e[1]]) + sum(12*cross(e, f) for f in edges if f != e) + sum(15*through(e, i) for i in m)
                for i in ids:
                    c += 0.06*abs(row[i]) + (1.5*abs(row[i]) if i in main else 0) + sum(15*through(e, i) for e in edges)
                return c
            T = 6.0
            for s in range(steps):
                T = 6.0 * (1 - s/steps) + 0.02
                i = rnd.choice(list(m)); c = bycol[col[i]]
                r = rnd.randint(-H, H)
                if r == row[i]: continue
                j = next((k for k in c if row[k] == r), None)
                ids = [i] + ([j] if j is not None else [])
                a = cost(ids); old = row[i]; row[i] = r
                if j is not None: row[j] = old
                b = cost(ids)
                if b > a and rnd.random() >= math.exp((a-b)/T):
                    row[i] = old
                    if j is not None: row[j] = r
            total = (sum(cross(edges[x], edges[y]) for x in range(len(edges)) for y in range(x)),
                     sum(through(e, i) for e in edges for i in m), cost(list(m)))
            if best is None or total < best[0]: best = (total, dict(row))
        row = best[1]
        top = min(row.values())
        w = max(col.values())*STEP_X + 32; h = (max(row.values())-top)*STEP_Y + 32
        bg = max(2048, max(w, h) + 2*PAD)
        x0, y0 = (bg-w)//2, (bg-h)//2
        for i, e in m.items():
            size = 32 if i in main else 24; off = (32-size)//2
            e.update({"x:3": x0 + col[i]*STEP_X + off, "y:3": y0 + (row[i]-top)*STEP_Y + off, "sizeX:3": size, "sizeY:3": size})
        self.lines[l]["properties:10"]["betterquesting:10"]["bg_size:3"] = bg
        print(f"{l} {self.lname(l)}: пересечений {best[0][0]}, линий под значком {best[0][1]}, столбцов {max(col.values())+1}, рядов {max(row.values())-top+1}")

    def place(self, l, pos):
        """Разложить главу вручную: {квест: (столбец, ряд)}."""
        m = self.members(l); assert set(pos) == set(m), set(pos) ^ set(m)
        x1, y1 = min(p[0] for p in pos.values()), min(p[1] for p in pos.values())
        w = (max(p[0] for p in pos.values())-x1)*STEP_X + 32; h = (max(p[1] for p in pos.values())-y1)*STEP_Y + 32
        bg = max(2048, max(w, h) + 2*PAD)
        for i, e in m.items():
            size = 32 if self.p(i)["ismain:1"] else 24; off = (32-size)//2
            e.update({"x:3": (bg-w)//2 + (pos[i][0]-x1)*STEP_X + off, "y:3": (bg-h)//2 + (pos[i][1]-y1)*STEP_Y + off})
        self.lines[l]["properties:10"]["betterquesting:10"]["bg_size:3"] = bg

    def move(self, i, src, dst):
        ql = self.lines[src]["quests:9"]
        k = next(k for k, e in ql.items() if e["id:3"] == i)
        e = ql.pop(k)
        self.lines[src]["quests:9"] = {f"{n}:10": x for n, x in enumerate(ql.values())}
        dl = self.lines[dst]["quests:9"]; dl[f"{len(dl)}:10"] = e

    def save(self): json.dump(self.d, open(self.path, "w", encoding="utf-8"), ensure_ascii=False, indent=1)


if __name__ == "__main__":
    b = Book()
    if sys.argv[1:2] == ["layout"]:
        for l in map(int, sys.argv[2:]): b.layout(l)
        b.captions(); b.save()
    sys.exit(1 if b.check() else 0)
