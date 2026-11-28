CreditCard is based on Card (https://github.com/jessepollak/card), which is abandoned upstream.
PrimeFaces Extensions now maintains these files directly.

Files:
- 0-card.js   minified Card build (melloware/card "primefaces" branch) with payment.ts bundled in.
- payment.ts  readable source of the bundled Payment library (card brands, formatting, validation).
- card.css    card styles, one block per brand (.jp-card-logo.jp-card-<type> and .jp-card.jp-card-<type>).

Changes made in this repo on top of that build (apply them by hand if you ever rebuild 0-card.js):
- Card brand table (payment.ts "cards" array, same array in 0-card.js):
  Mir detected while typing, Laser removed (discontinued), RuPay, Verve and UATP added,
  UnionPay Luhn check enabled, Discover no longer claims UnionPay 622xxx,
  Hipercard limited to its real BINs (no longer claims every 60xxxx),
  19-digit Visa/Discover/JCB/UnionPay, Diners 39xx/3095 and 14-19 digits.
- Card.prototype.cardTypes lists every brand once (Laser removed, duplicate UnionPay removed, new brands added).
- Template has logos for Mir, RuPay, Verve and UATP.
- normalizeEvent copies metaKey/ctrlKey; formatBackCardNumber checks metaKey (was the typo "meta").
- card.css: invalid content:\"\" in the Troy logo fixed, styles added for the new brands,
  Visa and Visa Electron use Visa Blue #1434CB (was a purple #191278); the Visa logo is italic with a gold #F7B600 accent.
- 0-card.js no longer injects its own copy of the CSS into <head> (webpack style-loader call removed).
  That copy was identical to the original card.css but overrode it, so card.css is now the only stylesheet.

When adding a brand: add it to the cards array in payment.ts AND 0-card.js, to cardTypes and the logo
template in 0-card.js, and add its three CSS rules in card.css.

To rebuild card.js from source (this loses the changes above unless they are ported to the fork):
1. Download https://github.com/melloware/card/tree/primefaces branch of code.
2. Execute "npm install"
3. Replace creditcard\node_modules\payment\lib\index.js with the contents of file .\payment.ts from this dir.
4. Execute "npm run compile" to build the new card.css and card.js files.
