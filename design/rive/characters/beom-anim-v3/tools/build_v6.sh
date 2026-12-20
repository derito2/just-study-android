#!/bin/zsh
# Rebuild Beom v3: assemble traced parts -> VectorCraft (pivots, layered export) -> Rive rig + animations -> verify.
set -e
S=/private/tmp/claude-501/s/859131302215/scratchpad; D=/Users/dero/Documents/JustStudyApp/design/rive/characters/beom-anim-v3
cd $S/orig && python3 -I ../tools/assemble5.py $D/vectorcraft/beom_piezas.svg
python3 $S/tools/vc_v3.py
cd $D/rive && rive svg ../vectorcraft/beom_capas.svg --out=art/beom_vec.rml --fragment --artboard=Beom >/dev/null
python3 -I $S/tools/rig_import5.py art/beom_vec.rml art/beom.rml $S/orig/rig5.json && rm art/beom_vec.rml
python3 -I $S/tools/anim5.py $S/orig/rig5.json $S/orig/sm5.rml $S/orig/vm5.rml
python3 -I $S/tools/splice5.py $S art/beom.rml
rive . --verify 2>&1 | tail -1
