import os
import re
from reportlab.lib.pagesizes import letter
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, HRFlowable
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib import colors

md_path = "/home/tryhackme/.cache/Google/AndroidStudio2026.2.3/projects/master-esp32-app.c86304d/.artifacts/5ba3fea9-21b5-4eff-82ed-a8eae4851144/project_architecture_report.artifact.md"
pdf_path = "/home/tryhackme/StudioProjects/master-esp32-app/project_architecture_report.pdf"

doc = SimpleDocTemplate(
    pdf_path,
    pagesize=letter,
    rightMargin=54, leftMargin=54,
    topMargin=54, bottomMargin=54
)

styles = getSampleStyleSheet()

title_style = ParagraphStyle(
    'ReportTitle',
    parent=styles['Heading1'],
    fontName='Helvetica-Bold',
    fontSize=18,
    leading=22,
    textColor=colors.HexColor('#1A237E'),
    spaceAfter=12
)

h1_style = ParagraphStyle(
    'ReportH1',
    parent=styles['Heading2'],
    fontName='Helvetica-Bold',
    fontSize=13,
    leading=17,
    textColor=colors.HexColor('#3F37C9'),
    spaceBefore=12,
    spaceAfter=6
)

h2_style = ParagraphStyle(
    'ReportH2',
    parent=styles['Heading3'],
    fontName='Helvetica-Bold',
    fontSize=10.5,
    leading=14,
    textColor=colors.HexColor('#222222'),
    spaceBefore=8,
    spaceAfter=3
)

body_style = ParagraphStyle(
    'ReportBody',
    parent=styles['Normal'],
    fontName='Helvetica',
    fontSize=9.5,
    leading=13.5,
    textColor=colors.HexColor('#2E2E2E'),
    spaceAfter=5
)

bullet_style = ParagraphStyle(
    'ReportBullet',
    parent=body_style,
    leftIndent=15,
    firstLineIndent=-10,
    spaceAfter=3
)

def clean_and_format(text):
    # Escape XML entities
    text = text.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    # Clean markdown links [text](url) -> text
    text = re.sub(r'\[([^\]]+)\]\([^\)]+\)', r'\1', text)
    # Clean markdown backticks `code` -> <code>code</code>
    text = re.sub(r'`([^`]+)`', r'<font face="Courier" size="9">\1</font>', text)
    # Clean markdown bold **text** -> <b>text</b>
    while '**' in text:
        text = text.replace('**', '<b>', 1)
        text = text.replace('**', '</b>', 1)
    return text

story = []

with open(md_path, 'r', encoding='utf-8') as f:
    lines = f.readlines()

for line in lines:
    line_str = line.strip()
    if not line_str:
        story.append(Spacer(1, 3))
        continue
    if line_str.startswith('---'):
        story.append(HRFlowable(width="100%", thickness=1, color=colors.HexColor('#CCCCCC'), spaceBefore=5, spaceAfter=5))
        continue
    if line_str.startswith('# '):
        story.append(Paragraph(clean_and_format(line_str[2:]), title_style))
    elif line_str.startswith('## '):
        story.append(Paragraph(clean_and_format(line_str[3:]), h1_style))
    elif line_str.startswith('### '):
        story.append(Paragraph(clean_and_format(line_str[4:]), h2_style))
    elif line_str.startswith('- ') or line_str.startswith('* '):
        story.append(Paragraph(f"• {clean_and_format(line_str[2:])}", bullet_style))
    else:
        story.append(Paragraph(clean_and_format(line_str), body_style))

doc.build(story)
print(f"PDF successfully generated at {pdf_path}")
