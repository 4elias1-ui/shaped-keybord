# -*- coding: utf-8 -*-
"""يوسّع قاموس الإنجليزية إلى ~20 ألف كلمة مرتبة بالأهمية التقريبية.
المصادر المحلية فقط (لا إنترنت): hunspell en_US (إملاء صحيح) + قائمة كلمات tesseract (ما ورد في نصوص حقيقية).
لا يوجد تردد حقيقي محلياً، لذا الترتيب بعد المستويات اليدوية تقديري (طول الكلمة، حجم عائلتها، شيوعها في القوائم)."""
import re,math,subprocess,os,sys
HERE=os.path.dirname(os.path.abspath(__file__))
TESS='/tmp/tess/words.txt'
def load_tess():
    if not os.path.exists(TESS):
        os.makedirs('/tmp/tess',exist_ok=True)
        subprocess.run('cd /tmp/tess && cp /usr/share/tesseract-ocr/5/tessdata/eng.traineddata . && combine_tessdata -u eng.traineddata eng. >/dev/null && dawg2wordlist eng.lstm-unicharset eng.lstm-word-dawg words.txt >/dev/null',shell=True,check=True)
    return set(w for w in open(TESS,encoding='utf-8').read().split('\n') if w)
T=load_tess()
low=set(w for w in T if re.fullmatch(r"[a-z]{2,}",w))
H={}
for line in open('/usr/share/hunspell/en_US.dic',encoding='utf-8',errors='ignore').read().split('\n')[1:]:
    if not line.strip(): continue
    w,_,fl=line.partition('/')
    if re.fullmatch(r"[a-z]{2,}",w): H[w]=len(fl)
BLOCK=set("""fuck fucks fucked fucking fucker shit shits shitty bitch bitches bastard bastards cunt cunts dick dicks cock cocks pussy pussies whore whores slut sluts nigger nigga fag fags faggot retard retards rape raped rapist porn porno penis vagina anus asshole assholes arse cum cums semen orgasm masturbate masturbation nazi nazis""".split())

def suffix_forms(w):
    out=[w+'s',w+'es',w+'ed',w+'d',w+'ing',w+'er',w+'ers',w+'est',w+'ly',w+'ness',w+'ment',w+'ments',w+'less',w+'ful']
    if w.endswith('e'): out+=[w[:-1]+'ing']
    if w.endswith('y'): out+=[w[:-1]+'ies',w[:-1]+'ied',w[:-1]+'ier',w[:-1]+'iest',w[:-1]+'ily']
    if re.search(r'[^aeiou][aeiou][^aeiouwxy]$',w): out+=[w+w[-1]+'ed',w+w[-1]+'ing',w+w[-1]+'er']
    return out
fam={}
for w in H:
    if w in low:
        fam[w]=sum(1 for f in suffix_forms(w) if f in low)
def score(w):
    return 2.2*math.log(1+fam.get(w,0))-0.42*len(w)+0.35*min(H.get(w,0),4)
stems=[w for w in H if w in low and w not in BLOCK]
stems.sort(key=lambda w:-score(w))
pool=[]; seen=set()
def add(w):
    if w not in seen and w not in BLOCK:
        seen.add(w); pool.append(w)
for w in stems:
    add(w)
    for f in suffix_forms(w):
        if f in low and (f in H or True): pass
# inflected forms of good stems (only those present in the real-text list)
top=stems[:12000]
forms=[]
for w in top:
    for f in suffix_forms(w):
        if f in low and f not in H and f not in seen and f not in BLOCK:
            forms.append((score(w)-0.8,f))
forms.sort(key=lambda x:-x[0])
ranked=[(score(w),w) for w in stems]+forms
ranked.sort(key=lambda x:-x[0])
out=[]; s2=set()
for sc,w in ranked:
    if w not in s2: s2.add(w); out.append(w)
if __name__=='__main__':
    print(len(stems),len(forms),len(out))
    for a,b in ((0,60),(3000,3040),(8000,8040),(14000,14040),(20000,20040),(26000,26040)):
        print(a,out[a:b])
