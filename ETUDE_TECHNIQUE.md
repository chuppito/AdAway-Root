# Exclusions root sur Pixel 8 Pro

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
