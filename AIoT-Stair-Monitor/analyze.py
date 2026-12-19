from pathlib import Path
from zipfile import ZipFile
import numpy as np
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.linear_model import LogisticRegression
import sys
X=[]; y=[]; groups=[]
if len(sys.argv)==1:
    for row in np.loadtxt(Path(__file__).with_name("features.csv"),delimiter=",",skiprows=1,dtype=str):
        groups.append(row[0]); y.append(int(row[1])); X.append(row[2:].astype(float))
    sys.argv.append("__features_only__")
for p in sorted(Path(sys.argv[1]).glob('[AB]_?scent_0?.zip'))+sorted(Path(sys.argv[1]).glob('[AB]_Descent_0?.zip')):
    features=[]
    with ZipFile(p) as z:
        for name in ['Accelerometer','Gyroscope']:
            a=np.loadtxt(z.open(name+'.csv'),delimiter=',',skiprows=1)
            t=a[:,0]; m=np.linalg.norm(a[:,1:4],axis=1)
            assert np.all(np.diff(t)>0) and np.isfinite(m).all()
            features.extend([np.std(m),np.percentile(m,95)])
            if name=='Accelerometer': print(p.stem,len(t),round((len(t)-1)/np.ptp(t),2),round(np.std(m),3))
    X.append(features); y.append(int('Ascent' in p.name)); groups.append(p.name[0])
X,y,g=map(np.array,(X,y,groups))
assert len(X)==12
for s in 'AB':
    test=g==s
    model=make_pipeline(StandardScaler(),LogisticRegression())
    model.fit(X[~test],y[~test])
    print(s,'true',y[test],'predicted',model.predict(X[test]))
