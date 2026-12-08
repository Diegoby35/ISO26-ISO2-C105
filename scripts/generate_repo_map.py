#!/usr/bin/env python3

"""
Generador automático de REPO_MAP.md para agentes de IA (Ahorro de tokens).

Escanea los módulos Java del proyecto (servidor, cliente-web, cliente-movil) y extrae
un índice compacto con las clases, interfaces, records, enums, firmas de métodos y sus
números de línea exactos (Lxx), ignorando compilados (target/) y archivos de sistema.

Uso manual:
    python scripts/generate_repo_map.py

Actualización automática:
    Se ejecuta solo mediante Git Hooks (post-commit, post-merge y post-checkout).
    Para instalar los hooks en un clon nuevo, ejecuta: python scripts/install_hooks.py
"""

import os
import re
from pathlib import Path

IGNORE_DIRS = {
    ".git", "target", ".mvn", ".idea", ".vscode",
    "node_modules", "dist", "build", ".venv", "venv", "__pycache__"
}

MODULE_PREFIXES = [
    ("servidor [main]", Path("servidor/src/main/java/es/uclm/esi/iso2/servidor")),
    ("cliente-web [main]", Path("cliente/cliente-web/src/main/java/es/uclm/esi/iso2/cliente/web")),
    ("cliente-movil [main]", Path("cliente/cliente-movil/src/main/java/es/uclm/esi/iso2/cliente/movil")),
    ("servidor [test]", Path("servidor/src/test/java/es/uclm/esi/iso2/servidor")),
    ("cliente-web [test]", Path("cliente/cliente-web/src/test/java/es/uclm/esi/iso2/cliente/web")),
]

KEY_ROOT_DOCS = [
    "pom.xml",
    "INSTRUCTIONS_AI/GUIA_DESARROLLO_CU.md",
    "INSTRUCTIONS_AI/",
    "INSTRUCTIONS_AI/Especificacion_CU.md",
]

TYPE_DECL_RE = re.compile(
    r"\b(?:public|protected|private|abstract|final|sealed|non-sealed|static|\s)*"
    r"\b(class|interface|record|enum)\s+([A-Za-z0-9_]+)(.*)"
)


def strip_comments_and_strings(line: str, in_block_comment: bool) -> tuple[str, bool]:
    out = []
    i = 0
    n = len(line)
    in_string = False
    in_char = False

    while i < n:
        ch = line[i]
        nxt = line[i + 1] if i + 1 < n else ""

        if in_block_comment:
            if ch == "*" and nxt == "/":
                in_block_comment = False
                i += 2
            else:
                i += 1
            continue

        if in_string:
            if ch == "\\" and nxt:
                i += 2
                continue
            if ch == '"':
                in_string = False
            out.append(" ")
            i += 1
            continue

        if in_char:
            if ch == "\\" and nxt:
                i += 2
                continue
            if ch == "'":
                in_char = False
            out.append(" ")
            i += 1
            continue

        if ch == "/" and nxt == "*":
            in_block_comment = True
            i += 2
            continue
        if ch == "/" and nxt == "/":
            break
        if ch == '"':
            in_string = True
            out.append('"')
            i += 1
            continue
        if ch == "'":
            in_char = True
            out.append("'")
            i += 1
            continue

        out.append(ch)
        i += 1

    return "".join(out), in_block_comment


def normalize_ws(text: str) -> str:
    return re.sub(r"\s+", " ", text).strip()


def clean_method_signature(decl: str) -> str:
    decl = normalize_ws(decl)
    decl = re.sub(r"^(?:public|protected|private|abstract|default|static|final|synchronized|native)\s+", "", decl)
    decl = re.sub(r"^(?:public|protected|private|abstract|default|static|final|synchronized|native)\s+", "", decl)
    if len(decl) > 105:
        decl = decl[:102] + "..."
    return decl


def parse_java_file(filepath: Path, is_test: bool = False) -> list[str]:
    try:
        lines = filepath.read_text(encoding="utf-8", errors="ignore").splitlines()
    except Exception:
        return []

    symbols: list[str] = []
    in_block_comment = False
    brace_depth = 0
    paren_depth = 0
    in_annotation = False

    stmt_tokens: list[str] = []
    stmt_start_line: int | None = None
    current_top_kind: str | None = None
    enum_constants_done = False

    def flush_statement(end_char: str, depth_before_brace: int):
        nonlocal stmt_tokens, stmt_start_line, current_top_kind, enum_constants_done

        raw_decl = normalize_ws(" ".join(stmt_tokens))
        line_no = stmt_start_line or 1
        stmt_tokens = []
        stmt_start_line = None

        if not raw_decl:
            return

        # Nivel 0: declaraciones principales (class, interface, record, enum)
        if depth_before_brace == 0 and end_char == "{":
            m = TYPE_DECL_RE.search(raw_decl)
            if m:
                kind, name, rest = m.group(1), m.group(2), m.group(3).strip()
                current_top_kind = kind
                enum_constants_done = False
                if kind == "record":
                    header = f"record `{name}{rest}`"
                else:
                    suffix = f" {rest}" if rest else ""
                    header = f"{kind} `{name}`{suffix}"
                if len(header) > 110:
                    header = header[:107] + "..."
                symbols.append(f"  - L{line_no}: {header}")
            return

        # Nivel 1: miembros dentro de la clase/interfaz/enum/record
        if depth_before_brace == 1:
            # Constantes de un enum
            if current_top_kind == "enum" and not enum_constants_done and end_char in {";", "}"}:
                consts = [c.split("(")[0].strip() for c in raw_decl.split(",") if c.strip()]
                if consts:
                    preview = ", ".join(consts[:8]) + ("..." if len(consts) > 8 else "")
                    symbols.append(f"    - valores: `{preview}`")
                enum_constants_done = True
                return

            # Clases o records internos (ej. dobles de prueba en *Test.java)
            if end_char == "{":
                m_inner = TYPE_DECL_RE.search(raw_decl)
                if m_inner:
                    kind, name, rest = m_inner.group(1), m_inner.group(2), m_inner.group(3).strip()
                    symbols.append(f"    - L{line_no}: {kind} `{name}`")
                    return

            # En archivos de test omitimos los métodos @Test individuales para no saturar el mapa
            if is_test:
                return

            # Métodos y constructores (tienen '(' y no son asignaciones de atributos)
            before_paren = raw_decl.split("(", 1)[0]
            if "(" in raw_decl and "=" not in before_paren:
                first_word = before_paren.strip().split()[-1] if before_paren.strip() else ""
                if first_word not in {"if", "for", "while", "switch", "catch", "synchronized"}:
                    sig = clean_method_signature(raw_decl)
                    symbols.append(f"    - L{line_no}: `{sig}`")

    for line_idx, raw_line in enumerate(lines, start=1):
        cleaned, in_block_comment = strip_comments_and_strings(raw_line, in_block_comment)
        i = 0
        n = len(cleaned)

        while i < n:
            ch = cleaned[i]

            if brace_depth <= 1:
                if in_annotation:
                    if ch == "(":
                        paren_depth += 1
                    elif ch == ")":
                        paren_depth = max(0, paren_depth - 1)
                        if paren_depth == 0:
                            in_annotation = False
                    elif paren_depth == 0 and ch.isspace():
                        in_annotation = False
                    i += 1
                    continue

                if ch == "@" and paren_depth == 0 and not stmt_tokens:
                    in_annotation = True
                    while i + 1 < n and (cleaned[i + 1].isalnum() or cleaned[i + 1] in "._"):
                        i += 1
                    if i + 1 >= n or cleaned[i + 1] != "(":
                        in_annotation = False
                    i += 1
                    continue

            if ch == "(":
                if brace_depth <= 1:
                    if stmt_start_line is None:
                        stmt_start_line = line_idx
                    stmt_tokens.append(ch)
                paren_depth += 1
            elif ch == ")":
                if brace_depth <= 1:
                    stmt_tokens.append(ch)
                paren_depth = max(0, paren_depth - 1)
            elif ch == ";" and paren_depth == 0 and brace_depth <= 1:
                flush_statement(";", brace_depth)
            elif ch == "{":
                if paren_depth == 0 and brace_depth <= 1:
                    flush_statement("{", brace_depth)
                else:
                    stmt_tokens.clear()
                    stmt_start_line = None
                brace_depth += 1
            elif ch == "}":
                if brace_depth == 1 and current_top_kind == "enum" and not enum_constants_done and stmt_tokens:
                    flush_statement("}", 1)
                brace_depth = max(0, brace_depth - 1)
                if brace_depth == 0:
                    current_top_kind = None
                stmt_tokens.clear()
                stmt_start_line = None
            else:
                if brace_depth <= 1:
                    if not ch.isspace() and stmt_start_line is None:
                        stmt_start_line = line_idx
                    if stmt_start_line is not None:
                        stmt_tokens.append(ch)
            i += 1

    return symbols


def classify_file(rel_path: Path) -> tuple[str, str, bool]:
    for label, prefix in MODULE_PREFIXES:
        try:
            sub = rel_path.relative_to(prefix).as_posix()
            return label, sub, "[test]" in label
        except ValueError:
            continue
    return "otros", rel_path.as_posix(), "test" in rel_path.parts


def build_repo_map(root: Path) -> str:
    grouped: dict[str, list[tuple[str, list[str]]]] = {label: [] for label, _ in MODULE_PREFIXES}
    grouped["otros"] = []

    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = sorted(d for d in dirnames if d not in IGNORE_DIRS)
        for fname in sorted(filenames):
            fpath = Path(dirpath) / fname
            if fpath.suffix != ".java":
                continue
            rel_path = fpath.relative_to(root)
            section, short_path, is_test = classify_file(rel_path)
            symbols = parse_java_file(fpath, is_test=is_test)
            grouped[section].append((short_path, symbols))

    out = [
        "# REPO_MAP — Índice Automático de Símbolos\n",
        "> **Prefijos de ruta base (para reconstruir la ruta completa):**",
    ]
    for label, prefix in MODULE_PREFIXES:
        out.append(f"> - `{label}` → `{prefix.as_posix()}/`")
    out.append("")

    existing_docs = [doc for doc in KEY_ROOT_DOCS if (root / doc).exists()]
    if existing_docs:
        out.append("## Documentación y Build Raíz")
        for doc in existing_docs:
            out.append(f"- `{doc}`")
        out.append("")

    for section, entries in grouped.items():
        if not entries:
            continue
        out.append(f"## {section}")
        for short_path, symbols in entries:
            out.append(f"- **`{short_path}`**")
            out.extend(symbols)
        out.append("")

    return "\n".join(out).rstrip() + "\n"


if __name__ == "__main__":
    repo_root = Path.cwd()
    output_path = repo_root / "INSTRUCTIONS_AI" / "REPO_MAP.md"
    output_path.parent.mkdir(parents=True, exist_ok=True)
    content = build_repo_map(repo_root)
    output_path.write_text(content, encoding="utf-8")
    print(f"INSTRUCTIONS_AI/REPO_MAP.md generado correctamente ({len(content.splitlines())} líneas).")