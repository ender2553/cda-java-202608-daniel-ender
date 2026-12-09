"""Compile course business classes without Maven. Annotation shims have no behavior."""
import os
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[1]
os.umask(0o077)
with tempfile.TemporaryDirectory() as tmp:
    work = Path(tmp)
    classes = work / 'classes'
    classes.mkdir()
    for package, names in {
        'org.springframework.stereotype': ['Repository','Component','Service'],
        'jakarta.annotation': ['PostConstruct'],
        'org.springframework.web.bind.annotation': ['RestController','GetMapping','PathVariable','RequestMapping','RequestParam']
    }.items():
        for name in names:
            path = work / package.replace('.', '/') / (name + '.java')
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(f'package {package}; public @interface {name} {{ String value() default ""; }}')
    src = root / 'src/main/java'
    sources = [p for p in src.rglob('*.java') if p.name != 'LegacyMonolithApplication.java']
    sources.extend(work.rglob('*.java'))
    sources.extend([root / 'lab/MigrationCheck.java', root / 'src/test/java/com/rti/legacy/reporting/Lesson24ReportCases.java'])
    subprocess.run(['java', '-m', 'jdk.compiler/com.sun.tools.javac.Main', '-d', str(classes), *map(str, sources)], check=True)
    subprocess.run(['java', '-cp', str(classes), 'MigrationCheck'], check=True)
