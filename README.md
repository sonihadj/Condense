# Condense Neo4j Plugin

Ce projet implémente en Java une partie des algorithmes présentés dans l'article
**Reducing Large Graphs to Small Supergraphs: A Unified Approach (Condense)**, sous forme
de plugin Neo4j. L'objectif est d'identifier automatiquement le meilleur **pattern structurel**
d'un sous-graphe en minimisant un coût **MDL (Minimum Description Length)**.

Pour faciliter les tests des algorithmes, ceux-ci sont intégrés sous forme de procédures
Neo4j directement exécutables en Cypher.

## Fonctionnalités
- Plugin Java packagé en JAR (Maven)
- Procédure Neo4j pour détecter le **best pattern** d'un sous-graphe
- Procédure Neo4j pour construire un **super-graphe** (regroupement par composantes connexes)
- Patterns supportés : `STAR`, `CLIQUE`, `CHAIN`, `BIPARTITE_CORE`, `HYPERBOLIC`
- Sélection par coût MDL : `L(ω) + L(E+) + L(E-)`

## Principe du MDL

Dans l'article Condense, la qualité d'un pattern est évaluée par un coût MDL :

```
L(ω) + L(E+) + L(E-)
```

- **L(ω)** : coût pour encoder le modèle/pattern (type + paramètres).
- **L(E+)** : coût pour encoder les arêtes présentes qui ne sont pas expliquées par le modèle
  (liens présents mais non prédits par la structure du pattern).
- **L(E-)** : coût pour encoder les arêtes manquantes que le modèle prévoit mais qui n'existent pas
  (liens attendus par la structure mais absents).

Le **best pattern** est celui qui minimise cette somme (celui qui compresse le mieux le sous-graphe).

### Implémentation

1. **Construction du sous-graphe** (`SubgraphImpl`) : l'analyse est restreinte aux `ids` passés
   en entrée. Toutes les mesures (degrés, voisins, chemins, etc.) sont calculées uniquement sur
   cet ensemble.
2. **Génération des patterns candidats** (`PatternFactory.bestPatternFor(...)`) : construction
   des candidats `StarPattern`, `CliquePattern`, `ChainPattern`, `BipartiteCorePattern`,
   `HyperbolicPattern`. Chaque pattern fournit ses paramètres internes (centre, ordre,
   partitions, exposant...), c'est le `L(ω)`.
3. **Calcul MDL** (`CondenseMDLComputer`) : le coût est centralisé dans cette classe.
   - `L(ω)` dépend du type de pattern et de ses paramètres (ex. Star : centre + spokes ;
     Clique : taille ; Chain : ordre des nœuds ; Bipartite : partitions gauche/droite ;
     Hyperbolic : exposant de la loi de puissance).
   - `L(E+)` pénalise les arêtes hors modèle.
   - `L(E-)` pénalise les arêtes manquantes.

**Exemples d'interprétation** :
- Sur un sous-graphe dense, `CliquePattern` obtient un coût plus faible car `L(E-)` et `L(E+)`
  sont faibles (peu d'arêtes manquantes ou inattendues).
- Sur un sous-graphe en étoile, `StarPattern` minimise `L(ω)` (modèle très compact) tout en
  expliquant les arêtes principales.

## Prérequis
- Neo4j **5.24.0**
- Java 17+
- Maven

## Build
```powershell
mvn -DskipTests package
```

Le JAR est généré dans `target/`.

## Installation (Neo4j Desktop)
1. Copier le JAR généré depuis `target/` vers le dossier `plugins/` du DBMS Neo4j.
2. Redémarrer le DBMS.
3. Vérifier la configuration dans `neo4j.conf` :
```properties
dbms.security.procedures.allowlist=condense.*
dbms.security.procedures.unrestricted=condense.*
```

## Procédure : `condense.bestPattern`
```cypher
CALL condense.bestPattern(label, idProperty, ids, relType)
YIELD patternType, cost, nodeIds, details
```

**Paramètres**
- `label` : label Neo4j (ex : `Node`)
- `idProperty` : propriété id numérique (ex : `id`)
- `ids` : liste d'ids (numérique)
- `relType` : type de relation (chaîne vide = toutes relations)

## Procédure : `condense.supergraph`
```cypher
CALL condense.supergraph(label, idProperty, ids, relType)
YIELD supernodes, superedges
```

Cette procédure regroupe les nœuds en composantes connexes, calcule le meilleur pattern pour
chaque composante, puis construit un super-graphe en mémoire (aucune écriture en DB).

## Notes
- `ids` doit être une liste non vide de valeurs convertibles en `Long`.
- Les procédures sont read-only (pas de modification du graphe).
- Le pattern hyperbolique estime son exposant via régression log–log sur la distribution des degrés.
- Les `ids` doivent être numériques ; la procédure évalue un sous-graphe donné, la décomposition
  complète automatique du graphe reste un axe possible d'amélioration.

## Structure du projet
- `condense/neo4j/CondenseProcedures.java` : procédures Neo4j (`bestPattern`, `supergraph`)
- `condense/neo4j/GraphAccessorNeo4j.java` : accès au graphe Neo4j
- `condense/patterns/*Pattern.java` : patterns (`Star`, `Clique`, `Chain`, `BipartiteCore`, `Hyperbolic`)
- `condense/patterns/CondenseMDLComputer.java` : calcul du coût MDL
- `condense/patterns/PatternFactory.java` : génération et sélection du meilleur pattern
- `condense/patterns/Supergraph*.java` : structures et construction du super-graphe

## Tests réalisés

### Test 1 — petit graphe (5 nœuds)

Un sous-graphe de 5 nœuds a été construit manuellement pour chaque type de pattern
(`P_STAR`, `P_CLIQUE`, `P_CHAIN`, `P_BIPARTITE`), afin de vérifier que la procédure retourne
bien un pattern cohérent avec la structure observée. Sur le sous-graphe en étoile, la
procédure a correctement identifié `STAR` comme meilleur pattern :

```json
{
  "patternType": "STAR",
  "cost": 18.005500705807584,
  "nodeIds": [1, 2, 3, 4, 5],
  "details": { "center": 2, "spokes": [1, 3, 5] }
}
```

### Test 2 — graphe complexe (~60 nœuds)

Un graphe de 60 nœuds combinant les 5 structures a été généré, avec des ponts entre les
sous-structures pour compliquer la sélection :

```cypher
MATCH (n:Node) DETACH DELETE n;
UNWIND range(1,60) AS i
CREATE (:Node {id:i});

// STAR (1..12)
MATCH (c:Node {id:1})
MATCH (n:Node) WHERE n.id IN range(2,12)
CREATE (c)-[:LINK]->(n), (n)-[:LINK]->(c);

// CLIQUE (10..20) -> chevauche le STAR sur 10..12
MATCH (a:Node),(b:Node)
WHERE a.id IN range(10,20) AND b.id IN range(10,20) AND a.id < b.id
CREATE (a)-[:LINK]->(b), (b)-[:LINK]->(a);

// CHAIN (21..35)
UNWIND range(21,34) AS i
MATCH (a:Node {id:i}), (b:Node {id:i+1})
CREATE (a)-[:LINK]->(b), (b)-[:LINK]->(a);

// BIPARTITE (36..50) : left 36..40, right 41..50
MATCH (l:Node),(r:Node)
WHERE l.id IN range(36,40) AND r.id IN range(41,50)
CREATE (l)-[:LINK]->(r), (r)-[:LINK]->(l);

// HYPERBOLIC-like (51..60) : hubs = 51,52,53 vers 54..60
MATCH (h:Node) WHERE h.id IN [51,52,53]
MATCH (n:Node) WHERE n.id IN range(54,60)
WITH h,n WHERE rand() < 0.7
CREATE (h)-[:LINK]->(n), (n)-[:LINK]->(h);

// Ponts entre structures pour compliquer la sélection
MATCH (a:Node {id:12}),(b:Node {id:21}) CREATE (a)-[:LINK]->(b),(b)-[:LINK]->(a);
MATCH (a:Node {id:35}),(b:Node {id:36}) CREATE (a)-[:LINK]->(b),(b)-[:LINK]->(a);
MATCH (a:Node {id:50}),(b:Node {id:51}) CREATE (a)-[:LINK]->(b),(b)-[:LINK]->(a);
```

Appel de la procédure sur l'ensemble du graphe :

```cypher
CALL {
  MATCH (n:Node) RETURN collect(n.id) AS ids
}
CALL condense.bestPattern('Node','id',ids,'LINK')
YIELD patternType, cost, nodeIds, details
RETURN patternType, cost, nodeIds, details;
```

Résultat — la procédure identifie `CLIQUE` comme pattern dominant (coût minimal) :

| patternType | cost               | nodeIds                     |
|-------------|--------------------|------------------------------|
| `CLIQUE`    | 776.7769333827961  | [1, 2, 3, 4, 5, 6, 7, ... ]  |

Des tests supplémentaires (cas limites, variations d'ids, tailles et structures) ont par ailleurs
confirmé la stabilité de la procédure.

## Limites
- Les `ids` doivent être numériques.
- La procédure évalue un sous-graphe donné ; la décomposition complète automatique du graphe
  reste un axe possible d'amélioration.

## Conclusion
Le plugin fournit une base opérationnelle pour explorer et résumer des structures de graphes
dans Neo4j. Il valide le principe de détection automatique de patterns dominants, compatible
avec la logique **Condense**.

## Référence
Article : *Reducing Large Graphs to Small Supergraphs: A Unified Approach* (Condense).

## Auteur
HADJAB Sonia — p2212611
