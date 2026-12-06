# Design source

`porcelain/` holds the scripts that drew every Porcelain screen (`screens-*.js`, `lib.js`, `tokens.json`) and the app icon scripts (`icon/`). The drawn boards themselves (about 100 MB of images) are not kept in the working tree; they are in git history under the tag `archive/porcelain-design-boards`. To redraw any board: `node docs/design/porcelain/<script>.js` (needs Chrome, and Python with Pillow for the icon scripts).

`porcelain/construction.html` is the animated under-construction page used while the site was rebuilt.
