from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

OUT = r"C:\Users\ROG\IdeaProjects\MiniProjet\docs\Script_video_CampusFlow_FR.docx"
doc = Document()
sec = doc.sections[0]
sec.top_margin = sec.bottom_margin = Inches(.7)
sec.left_margin = sec.right_margin = Inches(.7)

for name in ("Normal", "Title", "Heading 1", "Heading 2"):
    style = doc.styles[name]
    style.font.name = "Times New Roman"
    style._element.rPr.rFonts.set(qn("w:eastAsia"), "Times New Roman")
doc.styles["Normal"].font.size = Pt(11)
doc.styles["Normal"].paragraph_format.space_after = Pt(5)
doc.styles["Title"].font.size = Pt(19)
doc.styles["Heading 1"].font.size = Pt(15)

def shade(cell, fill):
    pr = cell._tc.get_or_add_tcPr(); shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), fill); pr.append(shd)

def cell(cell, text, bold=False, white=False):
    cell.text = ""; p = cell.paragraphs[0]; p.paragraph_format.space_after = Pt(0)
    r = p.add_run(text); r.bold = bold; r.font.name = "Times New Roman"; r.font.size = Pt(9)
    if white: r.font.color.rgb = RGBColor(255, 255, 255)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.TOP

def add_section(title, duration, rows):
    doc.add_heading(title, level=1)
    p = doc.add_paragraph(); p.add_run("Durée indicative : " + duration).bold = True
    table = doc.add_table(rows=1, cols=3); table.style = "Table Grid"; table.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, text in enumerate(("Intervenant", "Texte à lire", "À montrer à l’écran")):
        cell(table.rows[0].cells[i], text, True, True); shade(table.rows[0].cells[i], "1F4E78")
    for who, speech, screen in rows:
        row = table.add_row().cells
        cell(row[0], who, True); shade(row[0], "D9EAF7")
        cell(row[1], speech); cell(row[2], screen)
    doc.add_paragraph()

title = doc.add_paragraph(style="Title"); title.alignment = WD_ALIGN_PARAGRAPH.CENTER
title.add_run("CampusFlow\nScript de vidéo de démonstration à deux personnes")
p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.add_run("Durée visée : 7 à 8 minutes\nEnregistrement d’écran avec deux voix").font.size = Pt(12)

doc.add_heading("Préparation avant l’enregistrement", level=1)
for x in (
    "Démarrer : BrokerApplication, puis ServerApplication, puis deux instances de ClientApplication.",
    "Préparer deux clients : student et staff. Garder le flux Live Activity visible.",
    "Préparer dans IntelliJ : architecture.md, ClientConnection.java, ServerApplication.java, EventPublisher.java, EventSubscriber.java, JndiServiceLocator.java, AuthorizationService.java et database.sql.",
    "Parler calmement et faire une courte pause à chaque changement d’écran."
): doc.add_paragraph(x, style="List Bullet")

add_section("1. Introduction", "0:00 – 0:40", [
    ("Personne 1", "Bonjour. Nous présentons CampusFlow, une application distribuée de gestion et de coordination des incidents sur un campus universitaire.", "Afficher l’écran de connexion CampusFlow."),
    ("Personne 2", "Elle permet à un étudiant de signaler un problème, au personnel de le traiter, et à un administrateur de superviser la plateforme.", "Se connecter avec student et afficher le dashboard."),
    ("Personne 1", "Notre objectif est de démontrer une vraie application répartie avec plusieurs clients, un serveur central, une base de données et un broker indépendant.", "Garder le dashboard affiché.")
])

add_section("2. Architecture générale", "0:40 – 1:30", [
    ("Personne 2", "Les clients JavaFX communiquent avec le serveur CampusFlow. Le serveur applique les règles métier et accède à la base H2.", "Afficher docs/architecture.md et son schéma."),
    ("Personne 1", "Apache ActiveMQ Artemis est un deuxième serveur : le broker de messages. Il ne gère ni les utilisateurs ni la base de données ; il diffuse les notifications.", "Pointer Artemis Broker et CampusEvents."),
    ("Personne 2", "En résumé : le client demande, le serveur contrôle et enregistre, H2 conserve les données, et Artemis diffuse les notifications.", "Laisser le schéma à l’écran.")
])

add_section("3. TCP : les demandes directes", "1:30 – 2:15", [
    ("Personne 1", "Nous utilisons des sockets TCP pour les opérations synchrones : connexion, création d’incident, consultation, attribution et résolution.", "Afficher ClientConnection.java puis ServerApplication.java."),
    ("Personne 2", "TCP est choisi car il garantit une livraison fiable et ordonnée. Une création ou une résolution d’incident ne doit pas être perdue.", "Afficher Request.java et Response.java."),
    ("Personne 1", "Les messages sont des objets JSON, une requête par ligne et une réponse par ligne. Cela rend le protocole lisible et évite la sérialisation Java native.", "Pointer les champs type, token et data.")
])

add_section("4. JMS et JNDI : les notifications", "2:15 – 3:15", [
    ("Personne 2", "JMS est utilisé pour les notifications asynchrones. Après une action importante, le serveur publie un événement comme INCIDENT_CREATED ou INCIDENT_RESOLVED.", "Afficher EventPublisher.java et EventType.java."),
    ("Personne 1", "Les événements sont publiés sur le Topic CampusEvents. Un Topic diffuse le même événement à plusieurs clients abonnés.", "Afficher EventSubscriber.java."),
    ("Personne 2", "JNDI permet de retrouver la ConnectionFactory et le Topic CampusEvents par leur nom. La ConnectionFactory crée la connexion vers Artemis, et CampusEvents est le canal de notification.", "Afficher jndi.properties puis JndiServiceLocator.java."),
    ("Personne 1", "Donc : TCP pour les commandes directes, JMS pour les événements temps réel, et JNDI pour localiser les ressources JMS depuis la configuration.", "Revenir au schéma général.")
])

add_section("5. Démonstration : création d’un incident", "3:15 – 4:30", [
    ("Personne 1", "Cette fenêtre est connectée avec le rôle étudiant, et celle-ci avec le rôle personnel.", "Afficher student et staff côte à côte."),
    ("Personne 2", "L’étudiant clique sur Report incident et renseigne le titre, la catégorie, le lieu, le nombre de personnes touchées et la description.", "Ouvrir le formulaire et saisir par exemple : Projecteur en panne, salle B204."),
    ("Personne 1", "À la validation, le client envoie CREATE_INCIDENT au serveur avec TCP. Le serveur vérifie le token et le rôle, puis enregistre l’incident dans H2.", "Valider. Montrer l’incident dans le tableau étudiant."),
    ("Personne 2", "Le serveur ajoute également une entrée dans l’historique et renvoie une réponse de succès au client.", "Montrer la nouvelle ligne et les statistiques.")
])

add_section("6. Démonstration : JMS et résolution", "4:30 – 5:45", [
    ("Personne 1", "Après l’enregistrement, le serveur publie INCIDENT_CREATED sur CampusEvents.", "Montrer la notification Live Activity du client staff."),
    ("Personne 2", "Le personnel reçoit l’événement par JMS sans actualiser constamment la page. Il sélectionne l’incident et clique sur Claim selected.", "Sur staff, sélectionner puis cliquer Claim selected."),
    ("Personne 1", "Ensuite, le personnel clique sur Resolve selected. Le serveur met à jour H2 et publie INCIDENT_RESOLVED.", "Cliquer Resolve selected. Montrer les badges et les deux flux d’activité."),
    ("Personne 2", "H2 reste la source de vérité. Même si un client est hors ligne, il récupère l’état actuel lorsqu’il se reconnecte avec TCP.", "Garder les deux clients et l’incident résolu visibles.")
])

add_section("7. Sécurité, données et concurrence", "5:45 – 6:45", [
    ("Personne 2", "Les rôles sont contrôlés côté serveur avec AuthorizationService. Cacher un bouton dans l’interface ne suffit pas : une requête non autorisée est aussi refusée par le serveur.", "Afficher AuthorizationService.java."),
    ("Personne 1", "Les mots de passe ne sont pas en clair : PasswordUtils utilise PBKDF2 avec un sel aléatoire et HMAC-SHA-256.", "Afficher PasswordUtils.java."),
    ("Personne 2", "H2 contient les tables users, incidents, comments et incident_history. Les repositories utilisent PreparedStatement pour éviter les injections SQL.", "Afficher database.sql et IncidentRepository.java."),
    ("Personne 1", "Le serveur gère plusieurs clients grâce à un pool de threads. Chaque connexion TCP est traitée par un ClientHandler.", "Afficher ServerApplication.java et ClientHandler.java.")
])

add_section("8. Conclusion", "6:45 – 7:25", [
    ("Personne 1", "CampusFlow est une application distribuée avec plusieurs clients, un serveur métier central, une base persistante et un broker JMS indépendant.", "Afficher les dashboards avec l’incident résolu."),
    ("Personne 2", "TCP sert aux requêtes fiables, JMS aux notifications temps réel, et JNDI localise les ressources JMS. Merci pour votre attention.", "Garder l’écran final quelques secondes avant d’arrêter l’enregistrement.")
])

doc.add_page_break(); doc.add_heading("Réponses rapides si l’enseignant interrompt", level=1)
for q, a in [
    ("Pourquoi TCP ?", "Pour les commandes synchrones et fiables : connexion, création, attribution et résolution."),
    ("Pourquoi JMS ?", "Pour diffuser des notifications temps réel à plusieurs clients sans polling permanent."),
    ("Pourquoi JNDI ?", "Pour récupérer ConnectionFactory et CampusEvents depuis une configuration centralisée."),
    ("Le broker est-il le serveur principal ?", "Non. Artemis est un serveur de messages ; ServerApplication est le serveur métier."),
    ("Pourquoi un Topic ?", "Parce qu’un même événement doit être envoyé à plusieurs clients connectés."),
    ("Pourquoi H2 ?", "C’est une base relationnelle légère, persistante et adaptée à une démonstration JDBC."),
    ("Pourquoi le client ne va pas directement à H2 ?", "Le serveur centralise la sécurité, les rôles, les transactions et la cohérence.")
]:
    p = doc.add_paragraph(); p.add_run(q + " ").bold = True; p.add_run(a)

doc.save(OUT)
print(OUT)
