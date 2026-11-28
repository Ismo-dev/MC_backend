# Messagerie découplée et enrôlement assisté — cahier des charges v2.0, §4.1

## Principe

Le métier ne parle qu'à `MessagerieService` : il met un message **en file** (table `message_sortant`) dans sa
transaction. Un envoi asynchrone le remet ensuite à la passerelle, à débit limité (anti-ban), avec nouvelles
tentatives espacées (30 s, 1 min, 2 min…) et **bascule sur le canal de secours** si le canal principal échoue.

- Un message dont le code a expiré n'est jamais envoyé (statut `EXPIRE`).
- Le texte (qui contient le code) est **effacé de la base** dès l'envoi, l'échec définitif ou l'expiration.
- Envoi conçu pour **une seule instance** de l'application (phase pilote).

## Configuration (variables d'environnement)

| Variable | Rôle | Défaut |
|---|---|---|
| `MESSAGERIE_CANAL_TELEPHONE` | `whatsapp`, `sms`, `log` (console), `aucun` | `log` |
| `MESSAGERIE_CANAL_TELEPHONE_SECOURS` | canal de bascule (ex. `sms`), vide = aucun | — |
| `MESSAGERIE_CANAL_EMAIL` | `email`, `log`, `aucun` (codes email non proposés) | `log` |
| `MESSAGERIE_DEBIT_MAX_PAR_MINUTE` | messages au plus par minute | 20 |
| `MESSAGERIE_INTERVALLE_MS` | pause entre deux envois | 1500 |
| `MESSAGERIE_MAX_TENTATIVES` | avant échec définitif | 5 |
| `WHATSAPP_URL`, `WHATSAPP_ENTETE_AUTH`, `WHATSAPP_JETON`, `WHATSAPP_CORPS` | passerelle WhatsApp | — |
| `SMS_URL`, `SMS_ENTETE_AUTH`, `SMS_JETON`, `SMS_CORPS` | opérateur SMS (phase 2) | — |
| `EMAIL_URL`, `EMAIL_ENTETE_AUTH`, `EMAIL_JETON`, `EMAIL_CORPS` | API d'email | — |

**Production** : le serveur refuse de démarrer si un canal est `log`, ou si le téléphone est `aucun`.

## Connecteur HTTP générique

Chaque canal fait un `POST` JSON vers `…_URL`. Le corps vient du modèle `…_CORPS`, où `{{destinataire}}`
(numéro au format `+223XXXXXXXX` ou email) et `{{message}}` sont remplacés (valeurs échappées pour JSON).
L'en-tête `…_ENTETE_AUTH: …_JETON` est ajouté si le jeton est défini. Réponse 2xx = message remis.

## Passerelle notif.ml (choix du 2026-11-25)

<https://notif.ml> (SahelPay / SMSV) : une seule API pour WhatsApp, SMS et email. WhatsApp part du numéro de
l'organisation associé par QR code, le SMS d'un téléphone Android appairé (sa carte SIM) ; pas d'identifiant
d'expéditeur. Envoi : `POST https://api.notif.ml/api/send`, clé dans `X-API-Key`, numéro au format `+223XXXXXXXX`
(celui de la plateforme). Réponse 200 (envoyé) ou 202 (programmé, ou mis en file après une coupure WhatsApp) : le
backend les compte comme remis ; 502 (échec de remise), 429 (quota) et 5xx déclenchent ses nouvelles tentatives puis
la bascule.

Ces valeurs sont **les défauts de `application.yaml`** : il suffit de fournir la clé `NTF_CLE` et de choisir les
canaux. Le fichier `.env` du dossier de lancement est importé (`spring.config.import`), au format `CLE=valeur`
(sans `export` ni guillemets) ; il est exclu de git.

```bash
# .env
NTF_CLE=ntf_live_xxx
MESSAGERIE_CANAL_TELEPHONE=whatsapp
MESSAGERIE_CANAL_TELEPHONE_SECOURS=sms
MESSAGERIE_CANAL_EMAIL=email
```

Détail (surcharges possibles) :

```bash
MESSAGERIE_CANAL_TELEPHONE=whatsapp
MESSAGERIE_CANAL_TELEPHONE_SECOURS=sms
MESSAGERIE_CANAL_EMAIL=email

WHATSAPP_URL=https://api.notif.ml/api/send
WHATSAPP_ENTETE_AUTH=X-API-Key
WHATSAPP_JETON=ntf_live_xxx
WHATSAPP_CORPS='{"to":"{{destinataire}}","channel":"whatsapp","message":"{{message}}","sensitive":true}'

SMS_URL=https://api.notif.ml/api/send
SMS_ENTETE_AUTH=X-API-Key
SMS_JETON=ntf_live_xxx
SMS_CORPS='{"to":"{{destinataire}}","channel":"sms","message":"{{message}}","sensitive":true}'

EMAIL_URL=https://api.notif.ml/api/send
EMAIL_ENTETE_AUTH=X-API-Key
EMAIL_JETON=ntf_live_xxx
EMAIL_CORPS='{"to":"{{destinataire}}","channel":"email","subject":"MaliCompétences","message":"{{message}}","sensitive":true}'
```

- `sensitive: true` : le texte (codes OTP, codes de consentement) n'est pas gardé dans l'historique notif.ml.
- Essais sans envoi réel : clé de test `ntf_test_…`, ou `"sandbox":true` dans le corps.
- Le backend garde **ses propres codes** (OTP, consentement, activation) : l'API OTP de notif.ml n'est pas utilisée,
  le contrôle des tentatives et le journal restent dans MaliCompétences.
- Quotas notif.ml : 60 envois/min (le backend en fait 20 au plus) ; par jour, 10 en Free, 1 000 en Starter,
  5 000 en Pro, 50 000 en Business. **Le plan Free ne suffit pas au pilote.**
- À confirmer avec le support (support@sahelpay.africa) avant la mise en service : couverture SMS des opérateurs
  maliens (Orange, Moov, Telecel) par le téléphone appairé, et usage d'un numéro WhatsApp associé par QR code en
  production (risque de blocage par WhatsApp en cas de gros volumes, comme toute passerelle non officielle).

## Autre passerelle étudiée (décision D5) : Module-WhatsApp-API

Dépôt : <https://github.com/Christophe03/Module-WhatsApp-API> (NestJS + Baileys, connexion d'un numéro WhatsApp
par code d'appairage, session persistante, indicateur « en train d'écrire » avant chaque envoi).

**À ajouter dans la passerelle avant la mise en service.** Dans sa version actuelle, elle n'expose que
`/api/whatsapp/session/{status,pair,disconnect}` et `/api/relances/{preview,trigger}` (campagnes de relance sur des
contacts en mémoire) : **aucune route pour envoyer un message à un numéro**, et **aucune authentification**. Il lui
faut une route d'envoi unitaire protégée par une clé, par exemple dans `WhatsappController` :

```ts
@Post('/messages') // => POST /api/whatsapp/session/messages (ou un contrôleur dédié /api/whatsapp/messages)
@HttpCode(HttpStatus.OK)
async envoyer(@Headers('x-api-key') cle: string, @Body() dto: { phoneNumber: string; message: string }) {
  if (!process.env.API_KEY || cle !== process.env.API_KEY) throw new UnauthorizedException();
  const id = await this.whatsappService.sendTextMessage(dto.phoneNumber, dto.message);
  return { success: true, messageId: id };
}
```

(un DTO `class-validator` est nécessaire : la passerelle refuse les propriétés non déclarées). `sendTextMessage`
existe déjà, accepte `+223XXXXXXXX` et lève une erreur si le compte n'est pas connecté : la passerelle renvoie
alors une 5xx, le backend retente puis bascule sur le canal de secours.

Configuration du backend correspondante :

```bash
MESSAGERIE_CANAL_TELEPHONE=whatsapp
WHATSAPP_URL=http://passerelle-whatsapp:3000/api/whatsapp/session/messages
WHATSAPP_ENTETE_AUTH=x-api-key
WHATSAPP_JETON=<même valeur que API_KEY de la passerelle>
WHATSAPP_CORPS='{"phoneNumber":"{{destinataire}}","message":"{{message}}"}'
```

Exploitation :

- Ne pas exposer la passerelle sur Internet (réseau privé avec le backend) : ses routes `session/*` permettent
  d'associer ou de déconnecter le numéro.
- La passerelle attend 1,5 s (« en train d'écrire ») avant chaque envoi : le délai `delai-ms` (10 s) suffit, et
  l'anti-ban du backend (20 messages/min, 1,5 s entre deux) s'y ajoute.
- Une seule passerelle et une seule instance du backend (décision D9).

Autres exemples (à adapter à la version de la passerelle installée) :

```bash
# Evolution API (WhatsApp, open-source)
WHATSAPP_URL=https://wa.exemple.ml/message/sendText/malicompetences
WHATSAPP_ENTETE_AUTH=apikey
WHATSAPP_JETON=<clé>
WHATSAPP_CORPS='{"number":"{{destinataire}}","text":"{{message}}"}'

# Bascule SMS en phase 2
MESSAGERIE_CANAL_TELEPHONE_SECOURS=sms
SMS_URL=https://sms.operateur.ml/api/envoi
SMS_JETON='Bearer <jeton>'
SMS_CORPS='{"to":"{{destinataire}}","body":"{{message}}"}'
```

## Enrôlement assisté (`agent:assisted_signup`)

1. `POST /api/v1/agent/inscriptions` `{"telephone","nom","prenom","email?","sexe?","communeId?"}`
   → **201** `{"utilisateurId","statut":"EN_ATTENTE_CONSENTEMENT","codeEnvoyeA":"+223••••••33","codeExpireLe"}`.
   Le compte est créé **inactif** ; un code de consentement (15 min) part sur le téléphone de la personne.
2. La personne communique le code à l'agent, qui le saisit :
   `POST /api/v1/agent/inscriptions/{utilisateurId}/consentement` `{"code":"123456"}` → **200** `{"statut":"ACTIF"}`.
   Le consentement, l'acceptation des conditions et la possession du numéro sont datés ; la personne reçoit un
   message lui indiquant de choisir son mot de passe avec « Mot de passe oublié ».
3. `POST /api/v1/agent/inscriptions/{utilisateurId}/consentement/renvoi` : nouveau code (1 minute minimum).

5 essais par code ; seul l'agent qui a commencé l'enrôlement (ou l'administration) peut le terminer.
Le champ `consentementRecueilli` de l'ancienne version est accepté mais ignoré.
