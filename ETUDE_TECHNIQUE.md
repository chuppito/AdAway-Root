# Exclusions root sur Pixel 8 Pro

## Alpha.4 · Validation de présence avant tout routage

Le Pixel a confirmé la sélection de Winwalk sans exclusion sous alpha.3. Empreinte de référence communiquée pour netd `f36823ab35f53283b4c925b4f9903b27fc169381647628c753bb5d710f75a293`. Une mise à jour des listes peut la changer. Comparer les lectures avant et après chaque expérience.

### Choix et limites

Le [modèle officiel Zygisk](https://github.com/topjohnwu/zygisk-module-sample) fournit les callbacks de spécialisation. En-tête [API v5](https://github.com/topjohnwu/zygisk-module-sample/blob/master/module/jni/zygisk.hpp) conservé dans lab/zygisk/include, blob Git 9749755fbc61d167fd2e0a2bd84a7cb63e821c7f. [Zygisk Next 1.5.2](https://github.com/Dr-TSNG/ZygiskNext/blob/v1.5.2/README.md) annonce le support des API classiques et des minima KernelSU exprimés en codes de version. La mention 3.4.1 seule ne les vérifie pas. La [FAQ](https://github.com/Dr-TSNG/ZygiskNext/wiki/Basics-%26-FAQ) distingue les applications visées par le démontage et l’application stricte de la liste. Sur la révision 864, « seulement unmount » reste à tester avec les profils réels des témoins. Ne changer aucune politique pour forcer un résultat. Si les profils diffèrent de celui visé, aucune extrapolation.

Le chargeur peut mapper la bibliothèque et appeler les callbacks dans d’autres processus. La sélection borne le travail et les traces du module, sans garantir un chargement exclusif. Si l’absence de tout mappage hors témoins est impérative, ne pas installer sur un téléphone personnel. Le module demande le déchargement après spécialisation. Il ne modifie aucun appel, montage ou descripteur client et ne lance aucun service. Seuls deux noms exacts et leurs variantes :worker avec répertoire de données cohérent, utilisateur 0, UID ordinaires distincts et session valide peuvent produire un marqueur après vérification de l’UID effectif. Pas de lecture des sélections générales. Les empreintes des APK sont contrôlées au lancement de session et par l’application, pas à chaque callback. Ne jamais remplacer les témoins pendant la session.

### Résultats Dell

Compilation séparée avec PowerShell 7 et NDK r28c via `lab/zygisk/build.ps1`. ELF ARM64 aligné 16 Kio, unique export zygisk_module_entry. ZIP SHA-256 `5de441f95850eb963314c76d36260f87dd7762f495d5e72c6651fca63414b7f5`. L’APK vérifie la version et le SHA-256 de la bibliothèque, pas une signature de module. Toute recompilation différente nécessite une nouvelle vérification.

Émulateur Android 17 x86_64, pages 4096. Exécutable de test du sélecteur validé sur 320 064 combinaisons, chemins et expiration. APK inchangés A UID 10235 PID 3013 et 3225, B UID 10236 PID 3460 et 3540, quatre traces LabDNS. Leurs requêtes localhost restent locales dans ce banc sans proxy. Les témoins historiques tentent HTTP localhost port 38764, vérifier l’absence de service et de proxy avant essai. Aucun test de routage ou TLS différentiel. Script Action testé avec pm simulé sur Dell, cycle C/S/OFF et refus en cas d’UID partagé, APK altéré ou désactivation. PresenceTest.java vérifie sur traces synthétiques les 16 masques par mode, les PID incohérents et les délais. Aucun de ces essais ne charge Zygisk Next.

Sur l’émulateur API 37, mise à jour depuis alpha.3, lancement des deux témoins et refus sans root vérifiés. Cycle C/S/OFF testé avec le gestionnaire de paquets Android et un répertoire temporaire, hors KernelSU. La limite de 3 000 lignes avant filtrage perdait les premières traces. Lecture désormais sur tout le tampon principal avec seulement les deux tags, puis filtrage par session. Un tampon déjà écrasé impose de recommencer.

### Procédure réservée à une validation explicite ultérieure

1. Sauvegarder les données, relever les profils, les versions, les paramètres réseau, l’état d’AdAway et l’empreinte hosts. Confirmer **avant** installation une méthode de récupération fonctionnelle pour ce Pixel et cette version exacte de KernelSU-Next, permettant de démarrer sans modules ou d’accéder à /data déchiffré. Sinon arrêter ici. Risques de plantages de processus, boucle de démarrage, incompatibilité du chargeur et exposition locale des UID et PID dans logcat. Ne pas utiliser d’applications sensibles pendant l’essai.
2. Après accord, mettre à jour l’APK AdAway Root et installer les deux témoins fournis sans privilège root. Vérifier leurs noms fr.chuppito.lab.first et fr.chuppito.lab.second, même libellé DNS witness. Vérifier l’empreinte du ZIP puis utiliser le gestionnaire KernelSU-Next. Aucun téléchargement ou flash par l’APK. Le ZIP contient module.prop, customize.sh, action.sh, skip_mount, disable et zygisk/arm64-v8a.so. Le gestionnaire gère son répertoire de préparation puis /data/adb/modules/adaway_lab_presence. Vérifier la désactivation demandée par disable. Pas de script de démarrage. Même sans ce drapeau aucune session initiale. Ne pas activer sans autorisation.
3. Après autorisation d’activation, activer ce seul module dans le gestionnaire et redémarrer. Relever les profils sans rien modifier. Forcer l’arrêt des deux témoins via Paramètres. Action du module doit afficher C. Attendre deux secondes, ouvrir Laboratoire Zygisk, A, attendre trois secondes, Retour, B, patienter puis Retour. Lire la session avec libsu et exporter. Quatre PID clients et quatre marqueurs concordants requis. Sinon arrêter les essais, désactiver et investiguer.
4. Même démarrage et mêmes UID, forcer à nouveau l’arrêt des deux témoins. Action doit afficher S. Répéter avec des PID neufs. Attendre quatre PID clients et deux marqueurs A uniquement. Une trace manquante peut aussi venir du tampon logcat, d’un filtrage, du profil ou du moment du lancement. Un marqueur est une observation locale, pas une attestation cryptographique. Conserver les deux rapports. Aucune déduction DNS.
5. Action suivante OFF supprime session. Les seuls fichiers temporaires du module sont session.tmp et session. Après 600 secondes les marqueurs cessent pour les prochains lancements, le fichier peut rester et Action avance toujours au mode suivant. Ne pas changer l’heure. Désactiver le module dans le gestionnaire, redémarrer et vérifier l’état initial et hosts. Pour retirer définitivement, supprimer uniquement ce module via le gestionnaire, redémarrer et désinstaller les témoins. Garder les données AdAway Root.
6. Si le démarrage échoue, appliquer la procédure de secours vérifiée avant essai, puis désactiver ce module dans le gestionnaire. Depuis une récupération déjà disponible avec données accessibles, le marqueur vide /data/adb/modules/adaway_lab_presence/disable permet de demander sa désactivation selon le [format KernelSU](https://kernelsu.org/guide/module.html). Redémarrer puis retirer le module et contrôler les autres modules. Ne pas effacer les données ni modifier les partitions. Aucun geste de secours spécifique à Next 3.4.1 n’a été validé ici.

### Condition pour poursuivre

Exiger C puis S reproductibles, arrêt puis retour à l’état initial. Si les callbacks sont indisponibles, examiner en banc isolé un résolveur Android instrumenté pour comparer le point de décision par UID, hors déploiement Pixel. Une redirection réseau par UID ne traite pas la réponse hosts locale et le proxy HTTP ne couvre pas les API ordinaires. Aucun remplacement par IP fixe. L’étape suivante doit tester séparément InetAddress, Bionic, caches Java et natifs, réseaux explicites et par défaut, A et AAAA, redémarrage des processus et transition Wi-Fi/mobile. Les clients actuels limités à localhost ne peuvent pas prouver ce test TLS. Il faudra deux clients ordinaires de référence inchangés visant un domaine contrôlé et un certificat valide, sans requête DNS volontaire de contournement. Refuser les UID ambigus. Comparer les deux applications en parallèle, blocage maintenu pour B, aucune modification hosts et retour au blocage de A après arrêt. Aucun essai Winwalk à ce stade.

## Alpha.3 · Séparer la sélection, la connexion et la résolution

### Point de départ réel

Le propriétaire a validé libsu sur le Pixel avec KernelSU 3.4.1 et /system/bin/su. Les deux PID de l’alpha.2 avaient le même UID. Sur le réseau mobile, le témoin standard a obtenu 127.0.0.1 avant et après le succès TLS 1.3 du client direct. Les deux empreintes du fichier vu par netd étaient identiques. Les trois publicitaires n’avaient qu’une ligne IPv4 chacun. Cela confirme l’explication par famille d’adresses ci-dessous. La résolution alternative avait aussi fonctionné en Wi-Fi. Ces mesures sur deux transports ne testent pas une bascule pendant une requête.

### Comparaison et décision

| Option | Critère de choix | Décision |
|---|---|---|
| Résolution explicite dans le client | Fonctionne sur le Pixel, exige un appel volontaire | Conservée pour le diagnostic |
| Routage HTTP au niveau du processus de test | Réversible, limité aux APK témoins signés. Les deux clients sont identiques du début à la fin de l’essai | Expérience de laboratoire pour dissocier accès au serveur et résultat DNS |
| Filtrage par UID de paquets DNS, DNS local | Une réponse hosts peut précéder tout paquet. Un intermédiaire peut perdre l’UID initial | Insuffisant |
| Module Zygisk Next | Pourrait observer un processus à sa spécialisation. Aucun point unique confirmé pour les caches Java, Bionic, les piles autonomes et les services délégués | Non retenu pour le déploiement |
| Modification du service de résolution | Permettrait théoriquement d’agir plus tôt. Incompatible avec les contraintes sur netd | Exclue |

La [FAQ Zygisk Next](https://github.com/Dr-TSNG/ZygiskNext/wiki/Basics-%26-FAQ) relie notamment le profil de démontage KernelSU à la liste d’exclusion. Le fait que le client voie un fichier différent ne dit pas si un module reçoit les événements de spécialisation. L’émulateur Android 17 disponible ne contient ni KernelSU-Next, ni Zygisk Next, ni BindHosts. Le chargement sélectif, la politique « seulement unmount » et la version exacte du Pixel restent non vérifiés. Aucun paquet système à installer. Aucune modification du téléphone ou des règles d’intégrité.

### Protocole reproductible du laboratoire

Le module Gradle lab est absent du graphe de livraison par défaut. Avec -PwithWitnesses, les tâches :lab:assembleFirstDebug, :lab:assembleSecondDebug et :lab:assembleFirstDebugAndroidTest créent les deux clients et l’APK de test séparé. Les clients utilisent InetAddress, getaddrinfo via JNI et HttpURLConnection, sans DnsResolver. Chaque application possède une activité et un service :worker. Conserver les mêmes APK clients entre les trois phases.

La cible est localhost, port 38764 sans écoute, sur l’émulateur jetable. Le nom de boucle locale est un témoin déterministe, pas une règle HaGeZi. Le serveur du Dell, limité à la boucle locale sur le port 38765, accepte uniquement une requête fixe et renvoie un identifiant aléatoire par essai. Il ne relaie aucune requête Internet. Le [test Android](lab/src/androidTest/java/fr/chuppito/lab/RoutingTest.java) cible le seul premier paquet de laboratoire. Il utilise [ProxySelector](https://developer.android.com/reference/java/net/ProxySelector) pour cette destination dans le processus principal, restaure le sélecteur précédent et se termine. La [plateforme de test](https://developer.android.com/reference/android/app/Instrumentation) ne confère aucun droit sur un APK tiers de production.

Comparer les traces simultanées des deux UID et des processus secondaires, avant, pendant et après l’essai. Un HTTP 200 ne vaut que pour la connexion si le corps est identique à l’identifiant émis côté Dell. Le critère DNS exigerait en plus que les API de résolution ordinaires du client sélectionné retournent une adresse différente, que le témoin conserve la réponse locale et que les contrôles reviennent à leur état initial. Ni un proxy HTTP ni un bouton de sélection ne démontrent ce critère.

### Résultats Android 17 x86_64 · 12 décembre 2026

Essai sur un AVD éphémère, sans AdAway, BindHosts ou Zygisk. Le script [run-emulator.ps1](lab/run-emulator.ps1) suppose le SDK Windows et l’AVD Medium_Phone_API_37.0. Il s’utilise après la compilation des trois APK de laboratoire. Les empreintes des deux clients sont restées identiques entre les essais. Au premier essai, le sélecteur attendait un chemin complet. Android lui transmet ici uniquement http://localhost:38764/ et la sélection a échoué. En limitant la décision au schéma, au nom et au port, tout en vérifiant le chemin sur le serveur, on obtient les réponses suivantes.

| Processus | Avant | Pendant | Après |
|---|---:|---:|---:|
| Premier, UID 10235 | 0/6 | 12/12 | 0/5 |
| Premier, :worker | 0/6 | 0/12 | 0/5 |
| Second, UID 10236 | 0/8 | 0/12 | 0/7 |
| Second, :worker | 0/8 | 0/12 | 0/7 |

Les valeurs sont des réponses HTTP 200 avec la valeur unique du serveur sur le nombre de mesures effectivement enregistrées. Les fenêtres avant et après sont plus courtes. Le processus principal du premier UID et celui du second étaient actifs simultanément. Java et getaddrinfo A ont conservé 127.0.0.1 sur les 100 mesures. La recherche native IPv6 de localhost renvoie EAI 7 dans cette configuration. Le retour après retrait a été testé en relançant les processus hors instrumentation. Les requêtes répétées ne permettent pas de mesurer séparément les caches ni de prouver leur invalidation. Pas de test mobile ou de transition Wi-Fi/mobile.

**Conclusion négative pour le DNS.** Le test isole une décision HTTP dans un seul processus, même à UID égal. Il ne rend pas le changement transparent pour une socket native, le processus secondaire, un client qui ignore le sélecteur ou un nom résolu au préalable. Pas de transposition à Winwalk, à TLS avec ce relais ou aux SDK publicitaires. La voie ne sera pas activée comme moteur root.

### Portée de l’APK du catalogue

Le menu Exclusions ROOT affiche les paquets visibles du profil courant, hors AdAway Root. La permission QUERY_ALL_PACKAGES sert à cet inventaire local. Les noms de paquets sélectionnés sont conservés dans les préférences privées. Leur UID est relu à chaque inventaire, les UID partagés sont signalés et les paquets absents peuvent être retirés. Une future politique réelle devrait aussi vérifier la signature après réinstallation et distinguer profils et processus isolés.

Le bouton active uniquement le contrôle des UID et l’observation du réseau par défaut au premier plan. La sortie de l’écran arrête ce contrôle. Aucun changement de routage. La compatibilité root est testée seulement sur demande. Le journal de session conserve au maximum 100 événements. L’export manuel peut contenir des noms de paquets, des UID et les informations du shell. L’export DNS et TLS reste accessible depuis l’écran initial.

## Phase 4.2 · AdAway Root 0.1.0-alpha.2

### Résultats Pixel communiqués par le propriétaire

Trois séries avec l’alpha.1, Android 17 sur Wi-Fi sans VPN ni DNS privé, AdAway officiel et HaGeZi Pro actifs, BindHosts en mode 6. La sonde voit deux lignes. Pour d.applovin.com, ms.applovin.com et pagead2.googlesyndication.com, getaddrinfo A et InetAddress renvoient 127.0.0.1. getaddrinfo AAAA renvoie une IPv6 publique. query et rawQuery donnent des A et AAAA publiques, RCODE 0, avec et sans cache local. Les deux contrôles répondent normalement. Les adresses évoluent avec les CDN. Aucun domaine ni UID n’est ajouté à une liste d’exclusion par cette observation.

### Pourquoi IPv6 passe

[RootModel.writeHosts](app/src/main/java/org/adaway/model/root/RootModel.java#L221-L240) écrit pour les noms bloqués une IPv4 et une deuxième ligne seulement si enableIpv6 est actif. Une redirection explicite ne produit que son adresse. [La valeur initiale est false](app/src/main/res/values/preferences.xml). Le fichier final peut être différent en présence d’une autre source ou d’un autre gestionnaire.

Dans [Android 17, _gethtent](https://android.googlesource.com/platform/packages/modules/DnsResolver/+/0aeaf9d222ec761b9e0443a01c7a06590b9d1b4f/getaddrinfo.cpp#1519), la ligne est convertie avec les contraintes de famille de l’appelant. Une adresse 127.0.0.1 ne satisfait pas AF_INET6 sans mappage. Si aucune entrée compatible n’est trouvée, la requête AAAA continue en DNS. Avec AF_UNSPEC, une seule entrée IPv4 peut suffire à satisfaire la recherche locale, ce qui explique aussi la différence possible avec InetAddress. Le cache Java peut prolonger un résultat. Ce comportement est normal par famille. Pour attribuer le cas particulier au contenu du fichier, vérifier que les lignes IPv6 sont effectivement absentes dans la vue de netd. Si elles sont présentes, comparer noms exacts, dates, processus résolveur et espace de montage avant de conclure. Une AAAA publique ne prouve pas une connexion IPv6. Aucun réglage IPv6 n’est changé.

### Autorisation et lecture

L’erreur ENOENT lors du lancement de su précède toute lecture du fichier. Elle ne permet pas de trancher entre indisponibilité, espace de montage et profil. [AdAway officiel](app/src/main/java/org/adaway/ui/welcome/WelcomeMethodFragment.java#L64-L72) consulte le shell libsu et le droit accordé. Ici [RootCheck](app/src/diagnostic/java/fr/chuppito/adawayroot/RootCheck.java) utilise la même bibliothèque 6.0.0 avec une session neuve, confirme isRoot et id -u, puis exige un PID netd unique. Le test du PATH est indicatif, même en cas de réponse négative. Les lectures échouent explicitement si le profil ou SELinux les interdit. Les empreintes SHA-256 avant et après lecture couvrent les octets du fichier, sans prouver son invariance à chaque instant.

Dans le gestionnaire [KernelSU-Next](https://github.com/KernelSU-Next/KernelSU-Next), contrôler le paquet fr.chuppito.adawayroot dans le bon utilisateur. L’autorisation d’org.adaway ne se transmet pas. La sonde ne peut pas lire la décision interne du gestionnaire. Aucun droit n’est demandé au démarrage. Le bouton dédié sollicite le shell même si la case est décochée. Les lectures facultatives des autres essais utilisent cette case. Aucune commande ne reçoit de domaine utilisateur. Les métadonnées des modules sont des indices d’installation, sans preuve de leur chargement.

### Témoins et limites de la preuve

- L’APK du catalogue lance son propre service privé :temoin sur demande. Ce processus garde getaddrinfo. Le processus de l’interface utilise explicitement DnsResolver.query A sans cache local. Deux PID, un UID. Le service reste lié pendant l’essai. Le témoin relève A, AAAA et le contrôle avant et après la connexion. Les mesures sont horodatées sur la même horloge monotone. Le premier relevé est demandé en parallèle de query. Le contrôle n’est pas contraint à contacter la boucle locale.
- Le laboratoire peut compiler :app:assembleControlDebug et :app:assembleDiagnosticDebug et installer le contrôle en premier sur un émulateur jetable. Le service externe n'accepte que la permission de signature, et le client vérifie la signature. Ce second paquet est réservé à cet essai à deux UID. Il ne fait pas partie de la livraison Pixel. Le témoin et le client sont coopératifs dans les deux cas.
- Le client refuse un VPN déclaré sur le réseau par défaut, vérifie le réseau entre les étapes et ouvre un socket lié à ce réseau vers une IPv4 candidate de d.applovin.com. TLS vérifie le certificat pour ce nom. Aucune requête HTTP, vidéo ou opération de récompense. L’hôte distant peut voir l’IP et le nom demandé. Une erreur TLS, un changement de réseau ou un témoin non bloqué interdit de conclure à l’écart attendu. La continuité de la protection officielle doit être contrôlée séparément, ainsi que l’absence de VPN hors du réseau observé.
- Le rapport cumulatif peut être copié ou exporté. Il conserve les essais de la session et est réinitialisé au lancement d’un nouvel essai s’il dépasse 100 000 caractères. Aucune règle persistante ni injection système.

### Zygisk Next et choix d’architecture

L’[API de spécialisation](https://github.com/topjohnwu/zygisk-module-sample/blob/master/module/jni/zygisk.hpp) fournit des informations de processus, dont UID et nom. Elle ne propose pas de choix DNS universel. Le [module zygisksu](https://github.com/Dr-TSNG/ZygiskNext/blob/main/module.yaml) et sa [FAQ](https://github.com/Dr-TSNG/ZygiskNext/wiki/Basics-%26-FAQ) distinguent l’implémentation root et sa liste d’exclusion. Le mode « seulement unmount » suggère une action sur les montages. Il ne fournit aucune preuve que les callbacks du module envisagé s’exécuteront sur la version 1.5.2-864. Une vue hosts à deux lignes ne répond pas à cette question. Seule une future mesure de présence, sans modification de résolution, dans un processus témoin et avec cette politique exacte pourrait lever ce doute. Aucun module installé ni politique changée.

| Chemin étudié | Difficulté pour un tiers intact |
|---|---|
| Java InetAddress | Cache positif et négatif avant résolution, connexions déjà ouvertes, chemins natifs indépendants. Une modification côté Java ne couvre pas les bibliothèques C. |
| Bionic getaddrinfo, android_getaddrinfofornetwork, gethostbyname | Les signatures, contraintes de famille, réseau explicitement sélectionné, ordre des adresses, codes EAI, durée de vie des structures et DNS64 doivent être conservés. Une substitution unique ne couvre ni les requêtes brutes ni un cache déjà rempli. |
| WebView, Cronet et bibliothèques | [Chromium](https://chromium.googlesource.com/chromium/src/net/+/refs/heads/main/dns/README.md) peut employer son propre cache et plusieurs résolveurs. Un processus isolé ou un service partagé peut avoir un autre UID. Un appel délégué ne peut être attribué au seul nom de processus. |
| API DnsResolver asynchrone ou relais natif | Utilisable dans un client coopératif. Une adaptation synchrone depuis un thread réseau pourrait créer attente circulaire et récursion. Un relais externe change l’identité réseau et doit préserver restrictions, DNS privé, délais et annulation. Aucun relais activé. |
| Zygisk complémentaire | Risque de panne du démarrage, chargement incertain sur la liste, couverture partielle, fragilité après mise à jour. UID partagé, secondaire non vérifié ou changement d’utilisateur impliquent de conserver le chemin normal. Un passage Wi-Fi/mobile doit invalider le réseau et les caches associés. |

Décision : conserver uniquement le prototype coopératif. Ni la voie Zygisk ni un relais local ne sont validés pour une application tierce. Les alternatives réseau et le point de décision dans le résolveur sont comparés plus bas. Aucun menu d’exclusion tant que le test simultané sur des clients intacts, le retrait et la restauration ne sont pas prouvés.

### Retrait et récupération

Pour cette alpha, fermer l’application suffit à interrompre les essais. Révoquer son autorisation dans KernelSU-Next et désinstaller uniquement AdAway Root si souhaité. Aucun composant de démarrage à retirer. Pour tout futur module, avant autorisation et installation manuelle, valider la méthode de mode sans échec propre au gestionnaire installé, sauvegarder les profils et préparer une récupération hors du système démarré. Au premier incident de démarrage, utiliser ce mode de secours pour empêcher le chargement des modules, désactiver le seul complément expérimental, redémarrer, puis le retirer depuis le gestionnaire et contrôler la configuration initiale. En l’absence de méthode de récupération vérifiée pour la version exacte, ne pas installer. Aucune procédure de flash incluse.

## Phase 4 · Sonde 0.1.0-alpha.1

L’expérience décrite plus bas est implémentée dans le module app sur test. Validation physique en attente. L’écran Diagnostic DNS s’ouvre directement. Le manifeste minimal ne déclare ni démarrage automatique, ni moteur de modification du fichier hosts, ni VPN, ni mise à jour. La compilation utilise `app/diagnostic.gradle` et garde le code historique séparé. La tâche est `:app:assembleDiagnosticRelease`. Les binaires natifs de la base sont emballés pour vérification, seul dnsprobe est chargé.

### Protocole reproductible

1. Garder la protection officielle active, sans VPN. Noter le réseau, le DNS privé et la version de la liste. Lancer sans root puis avec lecture de netd si souhaité. Le shell reçoit une commande de lecture fixe. Une absence de droit ou plusieurs PID ne doivent pas être interprétés comme un fichier vide. Le chemin /proc/PID/root reflète une vue du système de fichiers et ne prouve pas qu’elle sert à chaque appel.
2. Utiliser les cinq domaines proposés. example.org est un témoin présumé autorisé. Vérifier son absence des règles locales et ajouter au besoin un nom connu comme autorisé. Les domaines saisis sont transmis au résolveur configuré. Aucune requête HTTP, aucun chargement publicitaire. Les rapports peuvent contenir des IP privées.
3. Pour chaque nom, comparer getaddrinfo natif par famille, InetAddress.getAllByName combiné, puis query et rawQuery A et AAAA. Les deux dernières API sont appelées avec les options par défaut puis NO_CACHE_LOOKUP et NO_CACHE_STORE. [Documentation DnsResolver](https://developer.android.com/reference/android/net/DnsResolver). Les caches en amont et le cache Java restent possibles. Le mode normal ne garantit pas une réponse en cache. Les durées incluent l’ordonnancement. La résolution peut réchauffer un cache sans modifier les paramètres.
4. Répéter sur le même réseau, puis sur l’autre transport. Exporter le texte après chaque essai. Si le réseau par défaut change en cours de mesure, recommencer. Une rotation peut interrompre le test. Le délai par mesure est de dix secondes. Un appel natif trop long peut continuer après expiration. Une absence d’AAAA seule est fréquente et ne prouve aucun blocage.
5. Une boucle locale ou une adresse nulle est un indice de blocage. Une IP différente peut être une redirection, un serveur de filtrage ou une synthèse DNS64. Comparer les règles et les témoins. Une résolution réussie ne valide ni le TLS ni les vidéos.

### Ce qu’il resterait à démontrer

Le choix du chemin DNS appartient à l’appelant. Les options de DnsResolver ne s’appliquent qu’à la requête émise. Lier le processus de la sonde à un réseau ne change rien aux appels d’un autre UID. Une politique de domaine peut refuser une demande sans fournir de réponse alternative à la consultation de hosts. Un proxy DNS sur loopback n’est pas invoqué lorsqu’une réponse locale existe. Changer les adresses DNS du réseau modifierait la configuration partagée sans régler ce cas.

Un relais privé devrait reproduire les autorisations du client, son contexte réseau et les politiques de DNS privé, traiter tous les chemins de résolution et être démontable sans répercussion sur les autres processus. Aucun mécanisme standard de KernelSU-Next ou de BindHosts étudié ne garantit ces propriétés. Une réécriture après résolution ne peut pas retrouver de façon fiable le nom d’origine lorsque plusieurs milliers de noms aboutissent à 127.0.0.1. Conserver SELinux et les composants système intacts.

Avant de proposer une interface, il faudrait mesurer simultanément un client tiers intact et deux clients protégés, vérifier les UID réels, la suppression de l’exception et le redémarrage. Même une différence systématique entre rawQuery et getaddrinfo dans ce rapport ne valide aucune de ces conditions. Aucune modification expérimentale du téléphone n’est autorisée par le lancement de la sonde.

## Décision de phase 3

**Aucune exclusion fonctionnelle démontrée.** Conserver AdAway comme unique gestionnaire actif. La piste retenue pour une future expérience est de comparer deux chemins de résolution depuis une application témoin. Cette expérience exige un accord préalable. Elle ne débloquera pas Winwalk. Aucune interface d’exclusion root ne doit être activée sur cette seule base.

Le montage par application et le filtrage des paquets sortants, même combinés, ne couvrent pas les réponses locales du résolveur partagé. Une véritable exception exige de changer la décision avant cette réponse ou de disposer d’un autre chemin de résolution que l’application emprunte réellement. Aucun point de configuration par paquet Android répondant à ces conditions n’a été identifié dans les sources examinées.

## Observations et limites

Configuration déclarée : husky arm64, Android 17 (37), noyau 6.1.162, KernelSU-Next 33333, Zygisk Next 1.5.2-864-a4a72ce-release en démontage seul, BindHosts 2.1.5 mode 6, Systemless Hosts KSU désactivé, HaGeZi Pro. Les mesures proviennent du propriétaire. Aucun accès au Pixel pendant cette étude.

Winwalk voit deux lignes, sans d.applovin.com. netd voit 287 007 lignes dont une association de ce nom à 127.0.0.1. La reprise des vidéos lors de la pause globale implique le filtrage dans les conditions observées. Elle ne désigne ni un domaine unique ni une API précise. Le code -1000 ne suffit pas à attribuer la panne au DNS. Plusieurs régies, un cache négatif, un processus isolé ou une délégation à un service peuvent intervenir. La version effective du module Mainline et le processus qui lit hosts restent à relever sur cet appareil.

## Chaîne de décision

1. [RootModel](app/src/main/java/org/adaway/model/root/RootModel.java) construit un fichier privé à partir des entrées consolidées. copyHostsFile écrit par dd sur la cible système, ajuste propriétaire et droits et peut tenter un remontage. La désactivation écrit un fichier par défaut. Ce mécanisme ne sauvegarde pas à lui seul un fichier antérieur personnalisé. Aucun UID lecteur ne figure dans les lignes produites.
2. [BindHosts v2.1.5](https://github.com/bindhosts/bindhosts/blob/d3736af7105a476aaf2ab466ec7fa7ee2e138a03/module/service.sh) associe 6 à ksu_source_mod, qui appelle mount_bind sur le fichier du module vers /system/etc/hosts. [Le mode 6](https://github.com/bindhosts/bindhosts/blob/v2.1.5/Documentation/modes.md#mode6) repose sur try_umount côté KernelSU. Retirer un montage de la vue du processus client ne change pas celle d’un service préexistant. La version affichée de KSU ne prouve pas à elle seule les capacités du noyau.
3. En VPN, [VpnBuilder](app/src/main/java/org/adaway/vpn/worker/VpnBuilder.java#L93-L116) utilise addDisallowedApplication. Android soustrait alors le paquet au routage du VPN. [L’écran existant](app/src/main/java/org/adaway/ui/prefs/exclusion/PrefsVpnExcludedAppsActivity.java) conserve des noms de paquets via PreferenceHelper et écarte les applications système. Chrome préinstallé doit pouvoir servir de témoin même dans ce cas. Réutiliser ultérieurement les composants visuels avec un stockage root distinct et un état vérifié séparé.

### AOSP android17-release, révisions figées

| Étape | Preuve et portée |
|---|---|
| Client | [Bionic](https://android.googlesource.com/platform/bionic/+/06356e41c5ed7b12220b24c05ba4fdb873b126a7/libc/dns/net/getaddrinfo.c#406) ouvre le proxy via dnsOpenProxy et sérialise la demande getaddrinfo. |
| Identité | [DnsProxyListener](https://android.googlesource.com/platform/packages/modules/DnsResolver/+/0aeaf9d222ec761b9e0443a01c7a06590b9d1b4f/DnsProxyListener.cpp#997) obtient cli->getUid() puis demande le contexte. [NetworkController](https://android.googlesource.com/platform/system/netd/+/43c893c7f33de178d6edaf5be49aed0794b3a917/server/NetworkController.cpp#320) y conserve uid, réseaux et marques. L’UID est celui du client direct du socket. Un service mandataire peut masquer l’initiateur. |
| Réponse locale | [explore_fqdn](https://android.googlesource.com/platform/packages/modules/DnsResolver/+/0aeaf9d222ec761b9e0443a01c7a06590b9d1b4f/getaddrinfo.cpp#493) appelle files_getaddrinfo avec dns_netid, sans UID. [Cette fonction](https://android.googlesource.com/platform/packages/modules/DnsResolver/+/0aeaf9d222ec761b9e0443a01c7a06590b9d1b4f/getaddrinfo.cpp#1552) lit hosts et ajoute les entrées personnalisées du réseau. Si elle trouve une réponse, dns_getaddrinfo est sauté. Un autre netId ne supprime donc pas le fichier commun. |
| Autres API | [gethostbyname](https://android.googlesource.com/platform/packages/modules/DnsResolver/+/0aeaf9d222ec761b9e0443a01c7a06590b9d1b4f/gethnamaddr.cpp#437) possède sa propre étape fichier. [ResNSendHandler](https://android.googlesource.com/platform/packages/modules/DnsResolver/+/0aeaf9d222ec761b9e0443a01c7a06590b9d1b4f/DnsProxyListener.cpp#1105) appelle resolv_res_nsend après contrôles. Ce chemin mérite une comparaison expérimentale avec getaddrinfo. |
| Cache | [res_cache](https://android.googlesource.com/platform/packages/modules/DnsResolver/+/0aeaf9d222ec761b9e0443a01c7a06590b9d1b4f/res_cache.cpp#1267) sélectionne un cache par réseau. Éviter toute insertion de réponses modifiées par application dans un cache partagé. Les caches Java, navigateur et SDK sont distincts. |

Une politique fiable doit distinguer profil Android et UID, réévaluer les associations après installation et refuser les UID partagés ou inconnus. Le nom de paquet seul ne suffit pas à authentifier un appel. Ne jamais étendre une exception à un service système commun.

## Comparaison des options

| Option | Conclusion |
|---|---|
| Démontage KSU ou Zygisk seul | Utile pour un lecteur direct. Le proxy partagé peut toujours répondre 127.0.0.1. |
| iptables owner, routage par UID, eBPF sur socket ou paquet | Un socket DNS direct peut être attribuable. Sur le chemin partagé, il faudrait mesurer son propriétaire effectif et la réutilisation des connexions. Si hosts répond, aucun paquet DNS à rediriger. La connexion à une adresse locale a déjà perdu le nom demandé. |
| DNS local par application | Un serveur UDP/TCP ne reçoit pas automatiquement l’UID Android. Il faudrait une attribution vérifiable avant résolution, traiter IPv6, DNS privé, DoH, changements de réseau et panne du service. Neutraliser hosts globalement pour le remplacer exposerait les autres applications en cas de panne. Écarté. |
| Relais natif du socket dnsproxyd dans un espace privé | Théoriquement assez tôt, avec identité du pair local. Nécessite un routage du socket par processus, les droits SELinux correspondants, la compatibilité avec un protocole interne et la préservation des restrictions réseau. Relayer sous l’UID root fausserait ces contrôles. Aucun mécanisme compatible démontré. |
| Module KSU natif autonome | Peut héberger une sonde ou un service. Les privilèges root ne redirigent pas les appels Bionic existants. Une injection dans Winwalk, une modification de netd, du noyau ou des règles SELinux sont hors périmètre. |
| Évolution du résolveur Android | Le contexte avant files_getaddrinfo permettrait en théorie de sélectionner un fichier de base par UID tout en conservant les entrées système et les contrôles réseau. Cela impliquerait de maintenir un composant système sensible aux mises à jour Mainline et de couvrir les autres API. Écarté sur le Pixel. |
| Liste blanche globale ou pause dynamique | Affecte Chrome et les autres UID, même durant une courte fenêtre. Incompatible avec l’objectif. |

## Expérience proposée, non exécutée

1. Après accord, relever sans écriture le réseau, le DNS privé, la version du résolveur, les UID par profil et les vues de montage. Contrôler le DNS sécurisé de Chrome sans le modifier. Ne pas déduire le comportement de Winwalk d’une commande Termux lancée sous root.
2. Dans une application témoin sans droit root, sur le même réseau, comparer getaddrinfo et [DnsResolver.rawQuery](https://developer.android.com/reference/android/net/DnsResolver) A et AAAA. Tester un nom bloqué confirmé dans hosts, un nom témoin permis et un nom inexistant. Relever code, adresses, durée et réseau. Répéter à froid et à chaud, sans vider globalement les caches. Respecter le résolveur configuré. Ne charger aucune publicité automatisée.
3. Si seule la résolution standard renvoie le blocage, cela établit une différence de chemin dans la sonde. Cela ne permet pas de forcer une application tierce à choisir rawQuery. Si les deux échouent, examiner aussi la politique du DNS amont et les réponses négatives. Désinstaller la sonde et effacer ses données de test.
4. **Point d’arrêt** si aucun moyen transparent, autorisé et réversible de sélectionner le chemin avant hosts n’est démontré. Aucun passage à la gestion graphique sur la foi du seul résultat de la sonde.

## Conditions de sécurité et recette ultérieure

La référence 6.1.4 utilise org.adaway. Pour une future variante installable en parallèle, appliquer fr.chuppito.adawayroot et AdAway Root, isoler les permissions et groupes déclarés dans le manifeste, actions, autorités, tâches et signature. Neutraliser les contrôles et téléchargements d’APK officiels (UpdateModel, ApkUpdateService, préférences et actions manuelles) sans toucher à la synchronisation des sources.

Conserver le fork en lecture seule vis-à-vis du système tant que l’original ou un autre générateur peut écrire. Un verrou interne au fork ne coordonne pas l’original. Si l’exclusivité ne peut être assurée, refuser toute écriture, y compris au démarrage et depuis les tâches planifiées.

Avant toute expérience avec écriture, exiger un plan approuvé et une sauvegarde privée vérifiée des sources, règles, préférences, planifications, état des modules et du fichier réellement monté avec empreinte, propriétaire, mode, contexte et origine du montage. Vérifier la possibilité de restauration avant d’agir. Au retour, arrêter le composant expérimental, restituer uniquement ses changements, rétablir le gestionnaire initial et comparer empreintes, montages et tests de résolution après redémarrage. Arrêt immédiat en cas de divergence.

Les onze critères restent ouverts. Vérifier ensemble le mode root actif, l’absence de VPN, l’exception de com.winwalk.android et une lecture vidéo normale, le blocage simultané dans com.android.chrome et une troisième application. Répéter après redémarrage, actualisation HaGeZi et retrait de l’exception. Tester aussi Wi-Fi, données mobiles, IPv4/IPv6, domaines autorisés, redirections et absence de panne. Terminer par une restauration complète vérifiée. Un journal de paquets DNS vide ne prouve rien pour une réponse locale.
