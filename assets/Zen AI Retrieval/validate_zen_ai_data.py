import json, datetime as dt
import os; P=os.path.dirname(os.path.abspath(__file__))+"/"
tax=json.load(open(P+"app_taxonomy.json",encoding="utf-8"))
it=json.load(open(P+"zen_ai_intents.json",encoding="utf-8"))
tc=json.load(open(P+"zen_ai_retrieval_test_cases.json",encoding="utf-8"))
errs=[]
cats={c["category_id"]:{s["subtype_id"] for s in c["subtypes"]} for c in tax["categories"]}
assert set(cats)=={"identity","education","finance","business","certificates","other"}
allsub={f"{c}.{s}" for c,ss in cats.items() for s in ss}
for g in tax["virtual_groups"]:
    for m in g["members"]+g["explicit_extra_members_on_request"]:
        if m not in allsub: errs.append(("group member",g["group_id"],m))
for k,v in tax["research_to_app_mapping"].items():
    if v not in allsub: errs.append(("mapping",k,v))
ids=[i["intent_id"] for i in it["intents"]]
if len(ids)!=len(set(ids)): errs.append("duplicate intent ids")
for o in it["resolution_order"]:
    if o not in ids: errs.append(("resolution_order unknown",o))
rk=set(it["response_templates"]["en"])
for i in it["intents"]:
    k=i["empty_result_response_key"]
    if k not in rk and k not in (None,"per_intent_empty_response_key"): errs.append(("missing template",i["intent_id"],k))
    q=i["clarification_policy"].get("question_key")
    if q and q not in rk: errs.append(("missing question template",q))
    for lang,lst in i["example_queries"].items():
        for e in lst:
            if lang in("hi","gu","en_hi_mixed","en_gu_mixed") and not e["needs_human_review"]: errs.append(("unflagged",e["text"]))
            s=e.get("slots",{})
            for key in ("category","subtype"):
                v=s.get(key)
                if v and key=="category" and v not in cats: errs.append(("bad cat",v))
                if v and key=="subtype" and v not in allsub: errs.append(("bad sub",v))
            if s.get("group") and s["group"] not in {g["group_id"] for g in tax["virtual_groups"]}: errs.append(("bad group",s["group"]))
# test cases
fx={d["id"]:d for d in tc["fixture_documents"]}
ref=dt.date.fromisoformat(tc["reference_date"])
def match(d,f):
    if "any_of" in f: return any(match(d,x) for x in f["any_of"])
    if "categories" in f and d["category"] not in f["categories"]: return False
    if "subtypes" in f and f'{d["category"]}.{d["subtype"]}' not in f["subtypes"]: return False
    if "file_type" in f and d["file_type"]!=f["file_type"]: return False
    if "folder" in f and not (d["folder"]==f["folder"] or d["folder"].startswith(f["folder"]+"/")): return False
    m=dt.date.fromisoformat(d["modified_at"])
    if "date_from" in f and m<dt.date.fromisoformat(f["date_from"]): return False
    if "date_to" in f and m>dt.date.fromisoformat(f["date_to"]): return False
    if f.get("favorite") and not d["favorite"]: return False
    if f.get("needs_review") and not d["needs_review"]: return False
    name=d["filename"].lower().replace("_"," ")
    for t in f.get("name_terms",[]):
        if t not in name: return False
    for t in f.get("text_terms",[]):
        if t not in d["ocr_text"].lower().split() and t not in d["ocr_text"].lower(): return False
    for t in f.get("person_terms",[]):
        if t not in name and t not in d["ocr_text"].lower(): return False
    return True
def recent_ok(d,days): return 0 <= (ref-dt.date.fromisoformat(d["modified_at"])).days <= days
intent_ids=set(ids); passed=0
for t in tc["test_cases"]:
    if t["expected_intent"] not in intent_ids: errs.append(("test intent",t["test_id"]))
    pool=[fx[i] for i in t.get("fixture_subset",fx.keys())]
    f=t["expected_filters"]
    res=[d for d in pool if match(d,{k:v for k,v in f.items() if k!="recent_days"}) and (recent_ok(d,f["recent_days"]) if "recent_days" in f else True)]
    res.sort(key=lambda d:(d["modified_at"],d["filename"].lower()),reverse=True)
    got=[d["id"] for d in res]
    exp=t["expected_result_ids"]
    if exp is None: ok=True
    elif exp=="ALL": ok= got==[d["id"] for d in sorted(pool,key=lambda d:d["modified_at"],reverse=True)]
    elif t["ordered"]: ok= got==exp
    else: ok= set(got)==set(exp)
    bad=set(t["must_not_include"])&set(got)
    if exp not in (None,"ALL") and set(t["must_not_include"])&set(exp): errs.append(("must_not overlaps expected",t["test_id"]))
    if not ok or bad: errs.append(("dataset mismatch",t["test_id"],got,exp,bad))
    else: passed+=1
print("intents:",len(ids),"| test cases:",len(tc["test_cases"]),"| consistent:",passed)
print("ERRORS:",errs if errs else "none")
