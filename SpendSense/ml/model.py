"""Build the portable demonstration model, or serve it from FastAPI."""
from pathlib import Path
import json
import random

path = Path(__file__).resolve().parents[1] / 'src/main/resources/forest.json'

def train():
    from sklearn.ensemble import RandomForestClassifier, IsolationForest
    rng = random.Random(35)
    rows, labels = [], []
    for _ in range(30000):
        amount = round(10 ** rng.uniform(1, 5), 2)
        abroad = int(rng.random() < .20)
        recent = rng.choices([0,1,2,3,5,8], weights=[50,22,10,8,6,4])[0]
        risk = (amount >= 30000) + (amount >= 70000) + abroad + (recent >= 3) + (recent >= 5)
        labels.append(int(rng.random() < [.01,.13,.58,.90,.98,.99][risk]))
        rows.append([amount, abroad, recent])
    model = RandomForestClassifier(n_estimators=32,max_depth=8,max_features=3,min_samples_leaf=15,random_state=8).fit(rows, labels)
    forest = []
    for estimator in model.estimators_:
        t = estimator.tree_
        forest.append([[int(t.feature[i]),float(t.threshold[i]),int(t.children_left[i]),
                        int(t.children_right[i]),round(float(t.value[i,0,1]/t.value[i,0].sum()),6)]
                       for i in range(t.node_count)])
    path.write_text(json.dumps(forest), encoding='utf8')
    # Compare outlier detection separately, without changing the portable scores.
    outliers = IsolationForest(random_state=8,contamination=.03).fit(rows)
    print('Example anomaly flags (1 normal, -1 unusual)',outliers.predict([[450,0,0],[95000,1,8]]))

if __name__ == '__main__':
    train()
else:
    from fastapi import FastAPI
    from pydantic import BaseModel, Field
    api = FastAPI(title='SpendSense scoring')
    forest = json.loads(path.read_text())
    class Features(BaseModel):
        amount: float = Field(gt=0,le=100000)
        abroad: bool
        recent: int = Field(ge=0)
    @api.post('/score')
    def score(data: Features):
        x = [data.amount, data.abroad, data.recent]
        total = 0
        for tree in forest:
            i = 0
            while tree[i][0] >= 0:
                feature, threshold, left, right, _ = tree[i]
                i = left if x[feature] <= threshold else right
            total += tree[i][4]
        return {'score':int(total*100/len(forest)+.5)}
