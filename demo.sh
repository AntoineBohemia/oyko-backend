#!/bin/bash
# Oyko Backend - Scenario de demo entretien (5-7 minutes)
# Usage: ./demo.sh
# Prerequis: docker compose up -d postgres && ./mvnw spring-boot:run

set -e
BASE="http://localhost:8080"
BLUE='\033[0;34m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

step() { echo -e "\n${BLUE}=== $1 ===${NC}\n"; }
ok() { echo -e "${GREEN}OK${NC}"; }
pause() { echo -e "\n${YELLOW}[Appuie sur Entree pour continuer]${NC}"; read -r; }

# -------------------------------------------------------
step "1. Health check"
curl -s "$BASE/actuator/health" | python3 -m json.tool
ok
pause

# -------------------------------------------------------
EMAIL="demo-$(date +%s)@oyko.space"

step "2. Inscription ($EMAIL)"
REGISTER=$(curl -s -w "\n%{http_code}" -X POST "$BASE/api/v1/auth/register" \
  -H "Content-Type: application/json" \
  -d "{
    \"email\": \"$EMAIL\",
    \"password\": \"SecurePass123\",
    \"prenom\": \"Antoine\",
    \"nom\": \"Moulin\"
  }")
echo "$REGISTER" | head -1 | python3 -m json.tool
echo "HTTP $(echo "$REGISTER" | tail -1)"
ok
pause

# -------------------------------------------------------
step "3. Connexion -> recuperation du JWT"
LOGIN=$(curl -s -X POST "$BASE/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -d "{
    \"email\": \"$EMAIL\",
    \"password\": \"SecurePass123\"
  }")
echo "$LOGIN" | python3 -m json.tool
TOKEN=$(echo "$LOGIN" | python3 -c "import sys,json; print(json.load(sys.stdin)['accessToken'])")
echo -e "\n${GREEN}Token JWT recupere${NC}"
pause

# -------------------------------------------------------
step "4. Profil utilisateur"
curl -s "$BASE/api/v1/me" -H "Authorization: Bearer $TOKEN" | python3 -m json.tool
ok
pause

# -------------------------------------------------------
step "5. Creation d'un compte bancaire"
ACCOUNT=$(curl -s -X POST "$BASE/api/v1/accounts" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "nom": "Compte Courant BNP",
    "banque": "BNP Paribas",
    "type": "courant",
    "solde": 3450.00
  }')
echo "$ACCOUNT" | python3 -m json.tool
ACCOUNT_ID=$(echo "$ACCOUNT" | python3 -c "import sys,json; print(json.load(sys.stdin)['id'])")
ok
pause

# -------------------------------------------------------
step "6. Categories (systeme + utilisateur)"
echo "Categories systeme disponibles :"
curl -s "$BASE/api/v1/categories" -H "Authorization: Bearer $TOKEN" | python3 -c "
import sys,json
cats = json.load(sys.stdin)
print(f'{len(cats)} categories au total')
for c in cats[:5]:
    print(f'  {c[\"icone\"] or \"-\":20s} {c[\"nom\"]:25s} {c[\"type\"]}')
print('  ...')
"
ok
pause

# -------------------------------------------------------
step "7. Creation d'une categorie personnalisee"
curl -s -X POST "$BASE/api/v1/categories" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "nom": "Crypto Trading",
    "icone": "bitcoin",
    "couleur": "#F7931A",
    "type": "depense",
    "budgetMensuel": 200.00
  }' | python3 -m json.tool
ok
pause

# -------------------------------------------------------
step "8. Creation de transactions"
curl -s -X POST "$BASE/api/v1/transactions" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"montant\": -85.50,
    \"compteId\": \"$ACCOUNT_ID\",
    \"description\": \"Courses Carrefour\",
    \"type\": \"DEBIT\",
    \"dateTransaction\": \"2026-05-14\"
  }" | python3 -m json.tool

curl -s -X POST "$BASE/api/v1/transactions" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"montant\": 2800.00,
    \"compteId\": \"$ACCOUNT_ID\",
    \"description\": \"Salaire Mai\",
    \"type\": \"CREDIT\",
    \"dateTransaction\": \"2026-05-05\"
  }" > /dev/null
echo -e "${GREEN}2 transactions creees${NC}"
ok
pause

# -------------------------------------------------------
step "9. Liste des transactions (pagination + filtres)"
curl -s "$BASE/api/v1/transactions?period=this-month&limit=10" \
  -H "Authorization: Bearer $TOKEN" | python3 -c "
import sys,json
data = json.load(sys.stdin)
print(f'Total: {data[\"total\"]} transactions')
for t in data['transactions']:
    print(f'  {t[\"dateTransaction\"]}  {t[\"montant\"]:>10}  {t[\"description\"]}  [{t[\"type\"]}]')
"
ok
pause

# -------------------------------------------------------
step "10. Charges fixes + agregations"
curl -s -X POST "$BASE/api/v1/recurring-charges" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "nom": "Netflix",
    "montant": 15.99,
    "frequence": "mensuel",
    "jourDuMois": 15
  }' > /dev/null

curl -s -X POST "$BASE/api/v1/recurring-charges" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "nom": "Assurance Auto",
    "montant": 360.00,
    "frequence": "trimestriel",
    "jourDuMois": 5
  }' > /dev/null

curl -s "$BASE/api/v1/recurring-charges" \
  -H "Authorization: Bearer $TOKEN" | python3 -c "
import sys,json
data = json.load(sys.stdin)
print(f'{len(data[\"chargesFixes\"])} charges fixes')
for c in data['chargesFixes']:
    print(f'  {c[\"nom\"]:25s} {c[\"montant\"]:>8} EUR  {c[\"frequence\"]:15s} prochain: {c[\"prochainPrelevement\"]}')
print(f'\nTotal mensuel: {data[\"totaux\"][\"totalMensuel\"]} EUR')
print(f'Total annuel:  {data[\"totaux\"][\"totalAnnuel\"]} EUR')
print(f'Timeline: {len(data[\"timeline\"])} prochaines echeances')
"
ok
pause

# -------------------------------------------------------
step "11. Investissements + plus-values"
curl -s -X POST "$BASE/api/v1/investments" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "nom": "ETF MSCI World",
    "type": "etf",
    "plateforme": "Boursorama",
    "quantite": 50,
    "prixAchatUnitaire": 85.00,
    "prixActuel": 5200.00
  }' > /dev/null

curl -s -X POST "$BASE/api/v1/investments" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "nom": "Appartement Lyon",
    "type": "immobilier",
    "montantAchat": 180000.00,
    "prixActuel": 210000.00
  }' > /dev/null

curl -s "$BASE/api/v1/investments" \
  -H "Authorization: Bearer $TOKEN" | python3 -c "
import sys,json
data = json.load(sys.stdin)
for i in data['investissements']:
    print(f'  {i[\"nom\"]:25s} {i[\"type\"]:12s} valeur: {i[\"valeurActuelle\"]:>10} EUR  +/- {i[\"plusValue\"]:>8} EUR ({i[\"plusValuePercent\"]}%)')
t = data['totaux']
print(f'\nValeur totale:  {t[\"valeurTotale\"]} EUR')
print(f'Total investi:  {t[\"totalInvesti\"]} EUR')
print(f'Plus-value:     {t[\"plusValueTotale\"]} EUR ({t[\"plusValuePercent\"]}%)')
"
ok
pause

# -------------------------------------------------------
step "12. Dettes"
curl -s -X POST "$BASE/api/v1/liabilities" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "nom": "Pret immobilier",
    "type": "immobilier",
    "preteur": "BNP Paribas",
    "capitalInitial": 200000.00,
    "capitalRestant": 165000.00,
    "tauxInteret": 3.25,
    "mensualite": 1100.00,
    "jourPrelevement": 5
  }' > /dev/null

curl -s "$BASE/api/v1/liabilities" \
  -H "Authorization: Bearer $TOKEN" | python3 -c "
import sys,json
data = json.load(sys.stdin)
for l in data['dettes']:
    print(f'  {l[\"nom\"]:25s} restant: {l[\"capitalRestant\"]:>10} EUR  mensualite: {l[\"mensualite\"]} EUR  prochain: {l[\"prochainPrelevement\"]}')
print(f'\nTotal capital restant:  {data[\"totaux\"][\"totalCapitalRestant\"]} EUR')
print(f'Total mensualites:     {data[\"totaux\"][\"totalMensualites\"]} EUR')
"
ok
pause

# -------------------------------------------------------
step "13. Bank Sync (mode mock)"
curl -s -X POST "$BASE/api/v1/bank/connect" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"callbackUrl": "https://app.oyko.space/callback"}' | python3 -m json.tool

echo ""
SYNC=$(curl -s -X POST "$BASE/api/v1/bank/sync" \
  -H "Authorization: Bearer $TOKEN")
echo "$SYNC" | python3 -m json.tool
echo -e "${GREEN}Comptes et transactions synchronises depuis le mock provider${NC}"
ok
pause

# -------------------------------------------------------
step "14. Budget du mois"
curl -s "$BASE/api/v1/budget?month=5&year=2026" \
  -H "Authorization: Bearer $TOKEN" | python3 -c "
import sys,json
data = json.load(sys.stdin)
p = data['profile']
print(f'Profil: {p[\"prenom\"]} {p[\"nom\"]}')
print(f'Revenus du mois: {data[\"revenusMois\"]} EUR')
print(f'Charges fixes: {data[\"totalChargesFixes\"]} EUR')
print(f'Enveloppes budget: {len(data[\"enveloppes\"])}')
print(f'Transactions du mois: {len(data[\"transactions\"])}')
"
ok
pause

# -------------------------------------------------------
step "15. Dashboard (agregation complete)"
curl -s "$BASE/api/v1/dashboard" \
  -H "Authorization: Bearer $TOKEN" | python3 -c "
import sys,json
data = json.load(sys.stdin)
p = data['profile']
print(f'Profil: {p[\"prenom\"]} {p[\"nom\"]}')
print(f'Comptes: {len(data[\"comptes\"])}')
print(f'Categories: {len(data[\"categories\"])}')
print(f'Charges fixes: {len(data[\"chargesFixes\"])}')
print(f'Dernieres transactions: {len(data[\"transactions\"])}')
pat = data['patrimoine']
print(f'\nPatrimoine:')
print(f'  Actifs:       {pat[\"totalActifs\"]} EUR')
print(f'  Dettes:       {pat[\"totalDettes\"]} EUR')
print(f'  Valeur nette: {pat[\"valeurNette\"]} EUR')
"
ok

echo -e "\n${GREEN}=== Demo terminee ===${NC}"
echo "Swagger UI: $BASE/swagger-ui/index.html"
echo "125 tests | 84% coverage | 16 regles ArchUnit | 40 endpoints"
