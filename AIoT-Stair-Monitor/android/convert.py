import json, random, struct, math
m=json.load(open('Stair_HGB_Model.json'))
assert m['features']==('Age Female BMI Visual_impairment Hearing_impairment Cognitive_difficulty Walking_difficulty Dressing_difficulty Independent_errand_difficulty Arthritis_history Depression_history Stroke_history Diabetes Prediabetes Renting_home Other_housing Poor_physical_health_days Poor_mental_health_days').split()
trees=m['trees']
def score(x):
 s=m['base_score']
 for t in trees:
  n=t[0]
  while not n['leaf']:
   v=x[n['feature']]
   left=n['missing_left'] if math.isnan(v) else v<=n['threshold']
   n=t[n['left' if left else 'right']]
  s+=n['value']
 return 1/(1+math.exp(-s))
random.seed(123)
def case(i):
 x=[random.randint(65,80),random.randrange(2),random.uniform(15,45)]+random.choices([0,1],k=9)
 for _ in range(2): x+=random.choice([[0,0],[0,1],[1,0]])
 x+=[random.randrange(31),random.randrange(31)]
 if i%2: x[random.randrange(18)]=math.nan
 return x
with open('www/model.bin','wb') as f:
 def put(fmt,*a):f.write(struct.pack('>'+fmt,*a))
 put('ddi',m['base_score'],m['decision_threshold'],len(trees))
 for tree in trees:
  put('i',len(tree))
  for n in tree:
   if n['leaf']:put('id',-1,n['value'])
   else:put('idii?',n['feature'],n['threshold'],n['left'],n['right'],n['missing_left'])
 for count in [32,2000]:
  if count==2000:f=open('check.bin','wb')
  put('i',count)
  for i in range(count):
   x=case(i);put('19d',*x,score(x))
