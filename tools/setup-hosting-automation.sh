#!/usr/bin/env bash
set -euo pipefail

# Run once in Google Cloud Shell as a project administrator.
PROJECT=balaz-klaber
POOL=klaber-github
PROVIDER=github
ACCOUNT=klaber-hosting-deploy
NUMBER=309112832188
EMAIL="${ACCOUNT}@${PROJECT}.iam.gserviceaccount.com"
REPO_ID=1499684748
OWNER_ID=355804807

command -v gcloud >/dev/null || { echo "Bitte Google Cloud Shell verwenden."; exit 1; }
[[ "$(gcloud projects describe "$PROJECT" --format='value(projectNumber)')" == "$NUMBER" ]] || {
  echo "Projekt konnte nicht eindeutig geprüft werden."; exit 1;
}
echo "Einrichtung für Firebase Hosting im Projekt $PROJECT."
echo "Es werden ein Dienstkonto und eine GitHub-Vertrauensverbindung angelegt."
echo "Das Konto erhält Hosting-Admin und API-Keys-Viewer. Nur der Hosting-Workflow"
echo "dieses Repositories auf main darf es verwenden. Es wird kein Schlüssel erstellt."
read -r -p "Einrichtung erlauben? Tippe JA: " answer
[[ "$answer" == JA ]] || { echo "Abgebrochen."; exit 1; }

# Never overwrite an existing trust relationship or reuse an unknown account.
if gcloud iam workload-identity-pools describe "$POOL" --project="$PROJECT" --location=global >/dev/null 2>&1 ||
   gcloud iam service-accounts describe "$EMAIL" --project="$PROJECT" >/dev/null 2>&1; then
  echo "Pool oder Dienstkonto existiert bereits. Bitte bestehende Einrichtung prüfen."
  exit 1
fi

gcloud services enable iam.googleapis.com iamcredentials.googleapis.com sts.googleapis.com \
  firebasehosting.googleapis.com apikeys.googleapis.com serviceusage.googleapis.com \
  cloudresourcemanager.googleapis.com --project="$PROJECT"

gcloud iam service-accounts create "$ACCOUNT" --project="$PROJECT" \
  --display-name="Kláber Firebase Hosting deployment"
gcloud iam workload-identity-pools create "$POOL" --project="$PROJECT" --location=global \
  --display-name="Kláber GitHub Actions"
gcloud iam workload-identity-pools providers create-oidc "$PROVIDER" \
  --project="$PROJECT" --location=global --workload-identity-pool="$POOL" \
  --issuer-uri="https://token.actions.githubusercontent.com" \
  --attribute-mapping="google.subject=assertion.sub,attribute.repository_id=assertion.repository_id,attribute.repository_owner_id=assertion.repository_owner_id,attribute.ref=assertion.ref,attribute.workflow_ref=assertion.workflow_ref" \
  --attribute-condition="assertion.repository_id=='$REPO_ID' && assertion.repository_owner_id=='$OWNER_ID' && assertion.ref=='refs/heads/main' && assertion.workflow_ref=='florianbalaz-gif/Magyar-Klaber/.github/workflows/firebase-hosting.yml@refs/heads/main'"

for role in roles/firebasehosting.admin roles/serviceusage.apiKeysViewer; do
  gcloud projects add-iam-policy-binding "$PROJECT" --member="serviceAccount:$EMAIL" \
    --role="$role" --condition=None --quiet >/dev/null
done
gcloud iam service-accounts add-iam-policy-binding "$EMAIL" --project="$PROJECT" \
  --role=roles/iam.workloadIdentityUser \
  --member="principalSet://iam.googleapis.com/projects/$NUMBER/locations/global/workloadIdentityPools/$POOL/attribute.repository_id/$REPO_ID" \
  --condition=None --quiet >/dev/null
echo "Einrichtung abgeschlossen. GitHub Actions kann nach der IAM-Verteilung veröffentlichen."
echo "Für die erste Veröffentlichung kann Firebase direkt aus Cloud Shell verwendet werden."
npx --yes firebase-tools@13 deploy --only hosting --project "$PROJECT" --non-interactive
