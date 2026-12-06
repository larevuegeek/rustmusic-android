"""
Les textes des fiches Google Play, mobile et TV, dans les cinq langues des apps.
Écrit fastlane/metadata/android/<langue>/{title,short_description,full_description}.txt
dans chaque projet (format lu par fastlane et F-Droid ; à copier dans la Play Console sinon).

    python tools/store/texts.py
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
PROJECTS = {'mobile': ROOT / 'rustmusic-android', 'tv': ROOT / 'rustmusic-android-tv'}

MOBILE = {
    'fr-FR': ("Écoutez votre bibliothèque en qualité studio, depuis votre propre serveur.", """\
RustMusic est l'application Android de RustMusic Server, le serveur de musique libre et gratuit que vous installez chez vous (NAS, ordinateur, Raspberry Pi…). Votre bibliothèque reste la vôtre : vos fichiers, sur votre serveur, partout avec vous.

Pas encore de serveur ? Touchez « Essayer la démo » sur le premier écran pour découvrir l'app avec une bibliothèque de démonstration, sans compte.

QUALITÉ STUDIO
• FLAC, ALAC, WAV, MP3, AAC, Opus… et même DSD et SACD, convertis à la volée par le serveur
• Badges Hi-Res et Lossless, détail du format, de la résolution et du débit de chaque morceau
• Qualité réglable séparément en Wi-Fi et en réseau mobile
• Normalisation du volume (ReplayGain), par morceau ou par album

VOTRE BIBLIOTHÈQUE, BIEN RANGÉE
• Albums, artistes, morceaux, genres, dossiers et playlists
• Recherche instantanée dans toute la bibliothèque
• Mix générés pour vous : à redécouvrir, Hi-Res, par genre, aléatoire…
• Vos propres mix, construits selon vos règles
• Paroles synchronisées, titres aimés, reprise de l'écoute là où vous l'aviez laissée

CONNEXION SIMPLE
• Le serveur est trouvé automatiquement sur votre réseau Wi-Fi
• Connexion par QR code, code d'appairage ou identifiants
• Plusieurs profils d'écoute sur un même compte

PARTOUT AVEC VOUS
• Cache d'écoute : les morceaux déjà écoutés se rejouent sans réseau
• Android Auto, widget, contrôles sur l'écran de verrouillage
• Écouter sur… : envoyez la musique vers un lecteur de votre réseau, le téléphone devient la télécommande
• Minuterie de mise en veille

RESPECT DE LA VIE PRIVÉE
Aucune publicité, aucun traceur, aucune donnée envoyée au développeur. L'app ne parle qu'à votre serveur.

Libre et open source. Disponible en français, anglais, espagnol, allemand et italien.

RustMusic Server est nécessaire pour écouter votre propre musique : rendez-vous sur rustmusic.dev pour l'installer.
"""),
    'en-US': ("Stream your music library in studio quality, from your own server.", """\
RustMusic is the Android app for RustMusic Server, the free and open-source music server you run at home (NAS, computer, Raspberry Pi…). Your library stays yours: your files, on your server, with you everywhere.

No server yet? Tap "Try the demo" on the first screen to explore the app with a demo library, no account needed.

STUDIO QUALITY
• FLAC, ALAC, WAV, MP3, AAC, Opus… and even DSD and SACD, converted on the fly by the server
• Hi-Res and Lossless badges, with the format, resolution and bitrate of every track
• Separate quality settings for Wi-Fi and mobile data
• Volume normalization (ReplayGain), per track or per album

YOUR LIBRARY, NEATLY ORGANIZED
• Albums, artists, tracks, genres, folders and playlists
• Instant search across your whole library
• Mixes made for you: rediscover, Hi-Res, by genre, shuffle…
• Your own mixes, built from your rules
• Synced lyrics, liked tracks, and pick up right where you left off

EASY TO CONNECT
• Your server is found automatically on your Wi-Fi network
• Sign in with a QR code, a pairing code or your credentials
• Several listening profiles on one account

WITH YOU EVERYWHERE
• Listening cache: tracks you've already played replay without a connection
• Android Auto, home screen widget, lock screen controls
• Listen on…: send the music to a player on your network, and your phone becomes the remote
• Sleep timer

PRIVACY FIRST
No ads, no trackers, no data sent to the developer. The app only talks to your server.

Free and open source. Available in English, French, Spanish, German and Italian.

RustMusic Server is required to play your own music: visit rustmusic.dev to install it.
"""),
    'es-ES': ("Escucha tu biblioteca con calidad de estudio, desde tu propio servidor.", """\
RustMusic es la app Android de RustMusic Server, el servidor de música libre y gratuito que instalas en casa (NAS, ordenador, Raspberry Pi…). Tu biblioteca sigue siendo tuya: tus archivos, en tu servidor, contigo en todas partes.

¿Aún no tienes servidor? Toca «Probar la demo» en la primera pantalla para descubrir la app con una biblioteca de demostración, sin cuenta.

CALIDAD DE ESTUDIO
• FLAC, ALAC, WAV, MP3, AAC, Opus… e incluso DSD y SACD, convertidos al vuelo por el servidor
• Insignias Hi-Res y Lossless, con el formato, la resolución y la tasa de bits de cada pista
• Calidad ajustable por separado en Wi-Fi y en datos móviles
• Normalización del volumen (ReplayGain), por pista o por álbum

TU BIBLIOTECA, BIEN ORDENADA
• Álbumes, artistas, pistas, géneros, carpetas y listas de reproducción
• Búsqueda instantánea en toda la biblioteca
• Mixes creados para ti: para redescubrir, Hi-Res, por género, aleatorio…
• Tus propios mixes, creados según tus reglas
• Letras sincronizadas, canciones favoritas y reanudación donde lo dejaste

CONEXIÓN SENCILLA
• El servidor se detecta automáticamente en tu red Wi-Fi
• Conexión con código QR, código de emparejamiento o credenciales
• Varios perfiles de escucha en una misma cuenta

CONTIGO EN TODAS PARTES
• Caché de escucha: las pistas ya escuchadas se vuelven a reproducir sin conexión
• Android Auto, widget y controles en la pantalla de bloqueo
• Escuchar en…: envía la música a un reproductor de tu red y el móvil se convierte en el mando
• Temporizador de apagado

PRIVACIDAD ANTE TODO
Sin anuncios, sin rastreadores, sin datos enviados al desarrollador. La app solo se comunica con tu servidor.

Libre y de código abierto. Disponible en español, inglés, francés, alemán e italiano.

Se necesita RustMusic Server para escuchar tu propia música: visita rustmusic.dev para instalarlo.
"""),
    'de-DE': ("Ihre Musikbibliothek in Studioqualität, direkt von Ihrem eigenen Server.", """\
RustMusic ist die Android-App für RustMusic Server, den freien und kostenlosen Musikserver, den Sie bei sich zu Hause betreiben (NAS, Computer, Raspberry Pi…). Ihre Bibliothek bleibt Ihre: Ihre Dateien, auf Ihrem Server, überall dabei.

Noch kein Server? Tippen Sie auf dem ersten Bildschirm auf „Demo ausprobieren“ und entdecken Sie die App mit einer Demo-Bibliothek, ganz ohne Konto.

STUDIOQUALITÄT
• FLAC, ALAC, WAV, MP3, AAC, Opus… und sogar DSD und SACD, vom Server direkt umgewandelt
• Hi-Res- und Lossless-Abzeichen, mit Format, Auflösung und Bitrate jedes Titels
• Qualität getrennt für WLAN und mobile Daten einstellbar
• Lautstärkeausgleich (ReplayGain), pro Titel oder pro Album

IHRE BIBLIOTHEK, GUT SORTIERT
• Alben, Künstler, Titel, Genres, Ordner und Playlists
• Sofortsuche in der gesamten Bibliothek
• Mixe für Sie: Wiederentdecken, Hi-Res, nach Genre, Zufall…
• Eigene Mixe nach Ihren Regeln
• Synchronisierte Songtexte, Lieblingstitel und Fortsetzen genau dort, wo Sie aufgehört haben

EINFACH VERBINDEN
• Der Server wird in Ihrem WLAN automatisch gefunden
• Anmeldung per QR-Code, Kopplungscode oder Zugangsdaten
• Mehrere Hörprofile in einem Konto

ÜBERALL DABEI
• Wiedergabe-Cache: Bereits gehörte Titel laufen auch ohne Verbindung
• Android Auto, Widget und Steuerung auf dem Sperrbildschirm
• Wiedergeben auf…: Senden Sie die Musik an einen Player in Ihrem Netzwerk, Ihr Telefon wird zur Fernbedienung
• Sleep-Timer

PRIVATSPHÄRE ZUERST
Keine Werbung, keine Tracker, keine Daten an den Entwickler. Die App spricht nur mit Ihrem Server.

Frei und Open Source. Verfügbar auf Deutsch, Englisch, Französisch, Spanisch und Italienisch.

Um Ihre eigene Musik zu hören, wird RustMusic Server benötigt: Besuchen Sie rustmusic.dev, um ihn zu installieren.
"""),
    'it-IT': ("La tua libreria musicale in qualità da studio, dal tuo server personale.", """\
RustMusic è l'app Android di RustMusic Server, il server musicale libero e gratuito che installi a casa tua (NAS, computer, Raspberry Pi…). La tua libreria resta tua: i tuoi file, sul tuo server, sempre con te.

Non hai ancora un server? Tocca «Prova la demo» nella prima schermata per scoprire l'app con una libreria demo, senza account.

QUALITÀ DA STUDIO
• FLAC, ALAC, WAV, MP3, AAC, Opus… e persino DSD e SACD, convertiti al volo dal server
• Badge Hi-Res e Lossless, con formato, risoluzione e bitrate di ogni brano
• Qualità regolabile separatamente in Wi-Fi e su rete mobile
• Normalizzazione del volume (ReplayGain), per brano o per album

LA TUA LIBRERIA, BEN ORDINATA
• Album, artisti, brani, generi, cartelle e playlist
• Ricerca istantanea in tutta la libreria
• Mix creati per te: da riscoprire, Hi-Res, per genere, casuale…
• I tuoi mix, costruiti secondo le tue regole
• Testi sincronizzati, brani preferiti e ripresa dell'ascolto da dove l'avevi lasciato

CONNESSIONE SEMPLICE
• Il server viene trovato automaticamente sulla tua rete Wi-Fi
• Accesso con codice QR, codice di abbinamento o credenziali
• Più profili di ascolto su un unico account

SEMPRE CON TE
• Cache di ascolto: i brani già ascoltati si riproducono anche senza rete
• Android Auto, widget e controlli nella schermata di blocco
• Ascolta su…: invia la musica a un lettore della tua rete, il telefono diventa il telecomando
• Timer di spegnimento

PRIVACY AL PRIMO POSTO
Nessuna pubblicità, nessun tracker, nessun dato inviato allo sviluppatore. L'app comunica solo con il tuo server.

Libera e open source. Disponibile in italiano, inglese, francese, spagnolo e tedesco.

Per ascoltare la tua musica serve RustMusic Server: visita rustmusic.dev per installarlo.
"""),
}

TV = {
    'fr-FR': ("Votre bibliothèque musicale en qualité studio, sur grand écran.", """\
RustMusic pour Android TV joue votre bibliothèque depuis RustMusic Server, le serveur de musique libre et gratuit que vous installez chez vous (NAS, ordinateur, Raspberry Pi…).

Pas encore de serveur ? Choisissez « Pas de serveur ? Essayer la démo » sur le premier écran pour découvrir l'app avec une bibliothèque de démonstration.

PENSÉE POUR LA TÉLÉCOMMANDE
• Connexion en quelques secondes avec un code d'appairage, sans rien taper d'autre
• Navigation aux flèches, grandes pochettes, textes lisibles depuis le canapé
• Veille musicale : quand la télécommande reste posée, la pochette s'affiche en grand, le vinyle tourne et l'heure s'affiche

QUALITÉ STUDIO
• FLAC, ALAC, WAV, MP3, AAC, Opus… et même DSD et SACD, convertis à la volée par le serveur
• Badges Hi-Res et Lossless
• Normalisation du volume, par morceau ou par album

VOTRE BIBLIOTHÈQUE
• Albums, artistes, playlists et genres
• Recherche dans toute la bibliothèque
• Mix renouvelés chaque jour : pour vous, par genre, par décennie, et vos propres mix
• Paroles, file d'attente, lecture aléatoire et répétition
• Plusieurs profils d'écoute sur un même compte

RESPECT DE LA VIE PRIVÉE
Aucune publicité, aucun traceur, aucune donnée envoyée au développeur. L'app ne parle qu'à votre serveur.

Libre et open source. Disponible en français, anglais, espagnol, allemand et italien.

RustMusic Server est nécessaire pour écouter votre propre musique : rendez-vous sur rustmusic.dev pour l'installer.
"""),
    'en-US': ("Your music library in studio quality, on the big screen.", """\
RustMusic for Android TV plays your library from RustMusic Server, the free and open-source music server you run at home (NAS, computer, Raspberry Pi…).

No server yet? Choose "No server? Try the demo" on the first screen to explore the app with a demo library.

BUILT FOR THE REMOTE
• Connect in seconds with a pairing code, nothing else to type
• Arrow-key navigation, large artwork, text you can read from the couch
• Music screensaver: when the remote is set down, the artwork fills the screen, the record spins and the time is shown

STUDIO QUALITY
• FLAC, ALAC, WAV, MP3, AAC, Opus… and even DSD and SACD, converted on the fly by the server
• Hi-Res and Lossless badges
• Volume normalization, per track or per album

YOUR LIBRARY
• Albums, artists, playlists and genres
• Search across your whole library
• Mixes refreshed every day: for you, by genre, by decade, plus your own mixes
• Lyrics, play queue, shuffle and repeat
• Several listening profiles on one account

PRIVACY FIRST
No ads, no trackers, no data sent to the developer. The app only talks to your server.

Free and open source. Available in English, French, Spanish, German and Italian.

RustMusic Server is required to play your own music: visit rustmusic.dev to install it.
"""),
    'es-ES': ("Tu biblioteca musical con calidad de estudio, en la pantalla grande.", """\
RustMusic para Android TV reproduce tu biblioteca desde RustMusic Server, el servidor de música libre y gratuito que instalas en casa (NAS, ordenador, Raspberry Pi…).

¿Aún no tienes servidor? Elige «¿Sin servidor? Prueba la demo» en la primera pantalla para descubrir la app con una biblioteca de demostración.

PENSADA PARA EL MANDO
• Conexión en segundos con un código de emparejamiento, sin nada más que escribir
• Navegación con las flechas, carátulas grandes y textos legibles desde el sofá
• Salvapantallas musical: cuando dejas el mando, la carátula ocupa la pantalla, el vinilo gira y se muestra la hora

CALIDAD DE ESTUDIO
• FLAC, ALAC, WAV, MP3, AAC, Opus… e incluso DSD y SACD, convertidos al vuelo por el servidor
• Insignias Hi-Res y Lossless
• Normalización del volumen, por pista o por álbum

TU BIBLIOTECA
• Álbumes, artistas, listas de reproducción y géneros
• Búsqueda en toda la biblioteca
• Mixes renovados cada día: para ti, por género, por década, y tus propios mixes
• Letras, cola de reproducción, aleatorio y repetición
• Varios perfiles de escucha en una misma cuenta

PRIVACIDAD ANTE TODO
Sin anuncios, sin rastreadores, sin datos enviados al desarrollador. La app solo se comunica con tu servidor.

Libre y de código abierto. Disponible en español, inglés, francés, alemán e italiano.

Se necesita RustMusic Server para escuchar tu propia música: visita rustmusic.dev para instalarlo.
"""),
    'de-DE': ("Deine Musikbibliothek in Studioqualität, auf dem großen Bildschirm.", """\
RustMusic für Android TV spielt deine Bibliothek von RustMusic Server ab, dem freien und kostenlosen Musikserver, den du bei dir zu Hause betreibst (NAS, Computer, Raspberry Pi…).

Noch kein Server? Wähle auf dem ersten Bildschirm „Kein Server? Probier die Demo aus“ und entdecke die App mit einer Demo-Bibliothek.

FÜR DIE FERNBEDIENUNG GEMACHT
• In Sekunden verbunden, mit einem Kopplungscode – sonst nichts zu tippen
• Navigation mit den Pfeiltasten, große Cover, Texte, die man vom Sofa aus lesen kann
• Musik-Bildschirmschoner: Liegt die Fernbedienung, füllt das Cover den Bildschirm, die Platte dreht sich und die Uhrzeit wird angezeigt

STUDIOQUALITÄT
• FLAC, ALAC, WAV, MP3, AAC, Opus… und sogar DSD und SACD, vom Server direkt umgewandelt
• Hi-Res- und Lossless-Abzeichen
• Lautstärkeausgleich, pro Titel oder pro Album

DEINE BIBLIOTHEK
• Alben, Künstler, Playlists und Genres
• Suche in der gesamten Bibliothek
• Täglich neue Mixe: für dich, nach Genre, nach Jahrzehnt, und deine eigenen Mixe
• Songtexte, Warteschlange, Zufallswiedergabe und Wiederholen
• Mehrere Hörprofile in einem Konto

PRIVATSPHÄRE ZUERST
Keine Werbung, keine Tracker, keine Daten an den Entwickler. Die App spricht nur mit deinem Server.

Frei und Open Source. Verfügbar auf Deutsch, Englisch, Französisch, Spanisch und Italienisch.

Um deine eigene Musik zu hören, wird RustMusic Server benötigt: Besuche rustmusic.dev, um ihn zu installieren.
"""),
    'it-IT': ("La tua libreria musicale in qualità da studio, sul grande schermo.", """\
RustMusic per Android TV riproduce la tua libreria da RustMusic Server, il server musicale libero e gratuito che installi a casa tua (NAS, computer, Raspberry Pi…).

Non hai ancora un server? Scegli «Nessun server? Prova la demo» nella prima schermata per scoprire l'app con una libreria demo.

PENSATA PER IL TELECOMANDO
• Connessione in pochi secondi con un codice di abbinamento, senza nient'altro da digitare
• Navigazione con le frecce, copertine grandi, testi leggibili dal divano
• Salvaschermo musicale: quando il telecomando resta fermo, la copertina riempie lo schermo, il vinile gira e compare l'ora

QUALITÀ DA STUDIO
• FLAC, ALAC, WAV, MP3, AAC, Opus… e persino DSD e SACD, convertiti al volo dal server
• Badge Hi-Res e Lossless
• Normalizzazione del volume, per brano o per album

LA TUA LIBRERIA
• Album, artisti, playlist e generi
• Ricerca in tutta la libreria
• Mix rinnovati ogni giorno: per te, per genere, per decennio, e i tuoi mix
• Testi, coda di riproduzione, riproduzione casuale e ripetizione
• Più profili di ascolto su un unico account

PRIVACY AL PRIMO POSTO
Nessuna pubblicità, nessun tracker, nessun dato inviato allo sviluppatore. L'app comunica solo con il tuo server.

Libera e open source. Disponibile in italiano, inglese, francese, spagnolo e tedesco.

Per ascoltare la tua musica serve RustMusic Server: visita rustmusic.dev per installarlo.
"""),
}

# Titre de la fiche : l'app TV est une app à part, nommée comme « YouTube for Android TV »
TITLES = {'mobile': {lang: 'RustMusic' for lang in MOBILE},
          'tv': {'fr-FR': 'RustMusic pour Android TV', 'en-US': 'RustMusic for Android TV',
                 'es-ES': 'RustMusic para Android TV', 'de-DE': 'RustMusic für Android TV',
                 'it-IT': 'RustMusic per Android TV'}}

if __name__ == '__main__':
    for app, texts in (('mobile', MOBILE), ('tv', TV)):
        for lang, (short, full) in texts.items():
            assert len(short) <= 80, (app, lang, len(short))
            assert len(full) <= 4000, (app, lang, len(full))
            assert len(TITLES[app][lang]) <= 30, (app, lang)
            d = PROJECTS[app] / 'fastlane/metadata/android' / lang
            d.mkdir(parents=True, exist_ok=True)
            (d / 'title.txt').write_text(TITLES[app][lang] + '\n', encoding='utf-8')
            (d / 'short_description.txt').write_text(short + '\n', encoding='utf-8')
            (d / 'full_description.txt').write_text(full, encoding='utf-8')
            print(f'{app:6} {lang}  courte {len(short):2}/80  complète {len(full):4}/4000')
