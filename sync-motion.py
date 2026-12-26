"""Run python sync-motion.py after editing MotionTokens.kt."""
from pathlib import Path
import re,json
root=Path(__file__).resolve().parent
tokens=(root/'app/src/main/java/com/foliospace/MotionTokens.kt').read_text()
data={k:float(v) for k,v in re.findall(r'const val (\w+)=([\d.]+)',tokens)}
for target in [root/'app/src/main/assets',root.parent/'folio-local/public']:
 if target.exists():
  (target/'motion.js').write_text('// Generated from MotionTokens.kt\nwindow.Motion=Object.freeze('+json.dumps(data)+');\n')
  # Each canvas runs as a self-contained WebView with an inline-only CSP.
  for page in target.glob('*studio.html'):
   content=page.read_text()
   content=re.sub(r'^const canvasMotion=.*$', 'const canvasMotion=Object.freeze('+json.dumps(data)+');',content,flags=re.M)
   page.write_text(content)
