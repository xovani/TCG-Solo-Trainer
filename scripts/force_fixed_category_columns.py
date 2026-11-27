from pathlib import Path
p=Path(__file__).resolve().parents[1]/"app/src/main/java/br/com/solotrainer/ui/DirectMatchActions.kt"
s=p.read_text(encoding="utf-8")
start=s.index("        val tiny = maxWidth < 310.dp")
end=s.index("    visible.singleOrNull { it.id == selected }",start)
fragment=s[start:end]
assert "if (tiny) Column" in fragment and "        } else {\n            Row(" in fragment
a=fragment.index('            Row(Modifier.fillMaxWidth()')
b=fragment.rindex('        }\n    }\n')
row=fragment[a:b]
assert row.startswith('            Row(')
new='''        val wide = maxWidth >= 620.dp
'''+row.replace('Modifier.width(if (wide) 176.dp else 108.dp)', 'Modifier.width(if (wide) 176.dp else if (maxWidth < 320.dp) 94.dp else 108.dp)')+'    }\n'
assert new.count('Row(')>=1
p.write_text(s[:start]+new+s[end:],encoding="utf-8")
print('All screen sizes now preserve a fixed left category column and independent right scroll')
