"""Export the same HTML slides, then verify the PDF's dimensions and text order."""
from pathlib import Path
import re
import subprocess
from weasyprint import HTML

root = Path(__file__).resolve().parent
pdf = root / 'VyaparFlow.pdf'
doc = HTML(filename=str(root / 'index.html')).render()
assert len(doc.pages) == 8 and all((p.width, p.height) == (1280, 720) for p in doc.pages)
assert any('hul.co.in/our-company/at-a-glance' in str(link) for link in doc.pages[3].links)
assert {
    'https://vyaparflow-frontend.vercel.app/',
    'https://youtu.be/3tfOctj_QQE',
    'https://github.com/Xombi17/vyaparflow',
    'https://github.com/Xombi17/vyaparflow/releases',
} <= {target for kind, target, *_ in doc.pages[-1].links if kind == 'external'}
doc.write_pdf(str(pdf))
pages = subprocess.check_output(['pdftotext', '-raw', str(pdf), '-'], text=True).split('\f')
assert len(pages) == 9 and not pages[-1].strip()
checks = [
    ('VyaparFlow', 'BUILD FOR BHARAT · ROUND 2', 'VOICE-FIRST INVENTORY', 'Small shops. Big possibilities.', 'using the language they already speak.', '10 Parle-G packets, 5 rupaye each.', 'Entry confirmed', 'Saved to shop catalog', 'Goa be chillin', 'Livelihoods and small business.', 'BUILT FOR BHARAT.'),
    ('The problem', 'Stock arrives while the shop', 'notebooks', 'separate tools', 'retype quantities and prices', 'who owes what'),
    ('Voice on the phone.', 'Speak the item', 'Review and confirm', 'shared catalog', 'physical Android phone', 'without a refresh', 'simulation', 'khaata'),
    ('9 million+', 'retail outlets', 'First users', 'Pilot segment', '7 May 2025', '10 July 2026', 'not an estimate of eligible shops.'),
    ('Designed around the shop.', 'Local entry and optional AI', 'Speech unavailable', 'Cloud cost & availability', 'Network or hosting loss', 'Local Docker walkthrough', 'Android', 'Voice & parsing', 'Review & save', 'Shared records', 'Web dashboard', 'Cloud AI is optional.'),
    ('manual entry as a fallback', 'Android voice', 'type the entry', 'Cloud voice', 'set usage caps', 'Shared records', 'Firebase availability', 'Web & API hosting', 'without provider keys', 'Live cross-device sync needs connectivity.'),
    ('Start in one market.', 'Recruit', 'Onboard', 'Observe', 'Expand', 'Proposed measures:', 'successful phone-to-laptop sync'),
    ('Small shops.', 'Smarter workdays.', 'Scan to open the live app', 'Explore the project', 'Live web app', 'YouTube demo', 'GitHub repository', 'Android APK releases', 'Thank you.', 'Goa be chillin'),
]
for page, terms in zip(pages, checks):
    text = re.sub(r'\s+', ' ', page)
    offsets = [text.index(term) for term in terms]
    assert offsets == sorted(offsets), (terms, offsets)
previews = root / 'previews'
previews.mkdir(exist_ok=True)
subprocess.run(['pdftoppm', '-scale-to', '1280', '-png', str(pdf), str(previews / 'slide')], check=True)
print(f'Verified {len(doc.pages)} 16:9 pages, hyperlinks, ordered text, and PNG previews.')
