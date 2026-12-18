"""Downloads Robolectric 4.18.1 + JUnit 4.13.2 with all dependencies into tests/ui/lib (checked by SHA-1).
Run once: python tests/ui/fetch_libs.py   (needs internet, ~60 MB)."""
import urllib.request,re,os,sys,hashlib,zipfile,io
import xml.etree.ElementTree as E
HERE=os.path.dirname(os.path.abspath(__file__));LIB=os.path.join(HERE,'lib')
R=["https://repo1.maven.org/maven2/","https://dl.google.com/dl/android/maven2/"]
def get(path):
    for r in R:
        try:return urllib.request.urlopen(r+path,timeout=120).read()
        except urllib.error.HTTPError as e:
            if e.code!=404:raise
    raise Exception("404 "+path)
def strip(x):
    for e in x.iter(): e.tag=e.tag.split('}')[-1]
    return x
P={}
def pom(g,a,v):
    k=(g,a,v)
    if k in P:return P[k]
    x=strip(E.fromstring(get(f"{g.replace('.','/')}/{a}/{v}/{a}-{v}.pom")))
    props={};mgmt={};par=x.find('parent')
    if par is not None:
        pp=pom(par.findtext('groupId').strip(),par.findtext('artifactId').strip(),par.findtext('version').strip());props.update(pp[0]);mgmt.update(pp[1])
    for e in x.findall('properties/*'):props[e.tag]=(e.text or '').strip()
    props['project.version']=props['version']=v;props['project.groupId']=g
    def s(t):
        for _ in range(5):
            if t and '${' in t:t=re.sub(r'\$\{([^}]+)\}',lambda m:props.get(m[1],m[0]),t)
        return t.strip() if t else t
    for d in x.findall('dependencyManagement/dependencies/dependency'):
        G,A,V=s(d.findtext('groupId')),s(d.findtext('artifactId')),s(d.findtext('version'))
        if d.findtext('scope')=='import':
            try:mgmt.update({k:w for k,w in pom(G,A,V)[1].items() if k not in mgmt})
            except Exception:pass
        else:mgmt[(G,A)]=V
    deps=[]
    for d in x.findall('dependencies/dependency'):
        if d.findtext('scope') in('test','provided','system') or d.findtext('optional')=='true':continue
        G,A=s(d.findtext('groupId')),s(d.findtext('artifactId'));V=s(d.findtext('version')) or mgmt.get((G,A))
        if V:deps.append((G,A,V.strip('[]').split(',')[0]))
    P[k]=(props,mgmt,deps);return P[k]
def key(v):return [int(t) if t.isdigit() else -1 for t in re.split(r'[.\-]',v)]
todo=[('org.robolectric','robolectric','4.18.1'),('junit','junit','4.13.2')];best={}
while todo:
    g,a,v=todo.pop(0)
    if (g,a) in best and key(best[g,a])>=key(v):continue
    best[g,a]=v
    try:todo+=pom(g,a,v)[2]
    except Exception as e:print('skip',g,a,v,e)
os.makedirs(LIB,exist_ok=True)
for (g,a),v in best.items():
    base=f"{g.replace('.','/')}/{a}/{v}/{a}-{v}";f=os.path.join(LIB,f'{a}-{v}.jar')
    if os.path.exists(f):continue
    for ext in('jar','aar'):
        try:b=get(base+'.'+ext)
        except Exception:continue
        try:want=get(base+'.'+ext+'.sha1').decode().split()[0]
        except Exception:want=None
        if want:assert hashlib.sha1(b).hexdigest()==want,base
        if ext=='aar':b=zipfile.ZipFile(io.BytesIO(b)).read('classes.jar')
        open(f,'wb').write(b);break
print(len(os.listdir(LIB)),'jars in',LIB)
