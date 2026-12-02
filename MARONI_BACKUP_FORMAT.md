# Format des sauvegardes Maroni IA

| Format | Utilisation |
|---|---|
| `MARONI-BACKUP-2` | Écriture dans les parcours local, secours, WebDAV et S3. |
| `MARONI-BACKUP-1` | Lecture de compatibilité bornée, si l'en-tête est reconnu. |
| ZIP historique | Import de compatibilité sur choix explicite, avec avertissement. |

Le format v2 commence par le marqueur ASCII de 15 octets et un sel aléatoire de 16 octets. PBKDF2-HMAC-SHA256 dérive une clé de 256 bits en 600 000 itérations. Tink utilise AES-GCM-HKDF avec des segments de 1 Mio et authentifie l'en-tête complet comme données associées. La charge utile est une archive ZIP avec paramètres, base de données et pièces jointes selon la sélection. Elle peut contenir des identifiants nécessaires à la restauration. Le mot de passe de l'archive reste séparé.

À l'import, le fichier déchiffré est temporaire et privé. L'application attend l'authentification de tous les segments avant l'extraction. Les limites de taille, de nombre d'entrées, de chemins et d'espace disponible s'appliquent avant la publication du staging de restauration. La restauration est appliquée au redémarrage avant l'ouverture de Room. Les modes normal et secours acceptent le format chiffré.

Les tests sources couvrent le cycle de chiffrement, les archives multisegment, l'altération et la troncature. Vérifier également l'arrêt en cours de transfert, le mauvais mot de passe, les limites de disque et la reprise sur un second appareil Android.
