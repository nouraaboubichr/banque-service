#!/usr/bin/env python3
"""Valide une instance fraîche de l'API (création et écritures sur des données de TP).
Exécuter seulement avec la base H2 de démonstration initialisée à neuf.
Usage : python validation/verify_http.py [http://localhost:8082]
"""
import json
import sys
from pathlib import Path
from urllib import request
BASE = sys.argv[1].rstrip("/") if len(sys.argv)>1 else "http://localhost:8082"
opener = request.build_opener(request.ProxyHandler({}))
results = {}

def test(name, query, variables=None, error=None):
    req = request.Request(BASE + "/graphql",
            data=json.dumps({"query":query,"variables":variables or {}}).encode(),
            headers={"Content-Type":"application/json","Accept":"application/json"})
    with opener.open(req,timeout=5) as resp:
        result = json.loads(resp.read())
        assert resp.status == 200
    results[name] = {"query":query,"variables":variables or {},"response":result}
    if error:
        assert error in result["errors"][0]["message"], result
    else:
        assert "errors" not in result, result
    print("OK",name)
    return result.get("data")

assert len(test("allComptes","query { allComptes { id solde dateCreation type } }")["allComptes"]) == 2
assert test("compteById","query { compteById(id:1) { id solde dateCreation type } }")["compteById"]["solde"] == 1500
assert test("variable","query($id:ID){compteById(id:$id){id type}}",{"id":"2"})["compteById"]["type"] == "EPARGNE"
assert test("saveCompte",'mutation { saveCompte(compte:{solde:1500.0,dateCreation:"2024/11/18",type:COURANT}){id solde type} }')["saveCompte"]["solde"] == 1500
assert test("totalSolde","query{totalSolde{count sum average}}")["totalSolde"] == {"count":3,"sum":6000.0,"average":2000.0}
assert test("depot",'mutation { addTransaction(transaction:{compteId:1,montant:500,date:"2024/11/18",type:DEPOT}){id montant date type compte{id solde}} }')["addTransaction"]["compte"]["solde"] == 2000
assert test("retrait",'mutation { addTransaction(transaction:{compteId:1,montant:200,date:"2024-11-19",type:RETRAIT}){id montant date type compte{id solde}} }')["addTransaction"]["compte"]["solde"] == 1800
assert len(test("compteTransactions","query{compteTransactions(id:1){id montant date type}}")["compteTransactions"]) == 2
assert len(test("allTransactions","query{allTransactions{id montant date type compte{id solde}}}")["allTransactions"]) == 2
assert test("transactionStats","query{transactionStats{count sumDepots sumRetraits}}")["transactionStats"] == {"count":2,"sumDepots":500.0,"sumRetraits":200.0}
test("compteInexistant","query{compteById(id:42){id}}",error="Compte 42 not found")
test("retraitRefuse",'mutation { addTransaction(transaction:{compteId:1,montant:9999,date:"2024-11-19",type:RETRAIT}){id} }',error="Solde insuffisant")
for route in ["/graphiql","/h2-console/"]:
    with opener.open(BASE+route,timeout=10) as resp:
        assert resp.status==200
        print("OK",route)
        results[route]={"status":resp.status}
(Path(__file__).parent/"http-results.json").write_text(json.dumps(results,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
print("12 appels GraphQL, et accès GraphiQL/H2 : OK")
