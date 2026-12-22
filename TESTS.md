# Kitty 2.0 test record

The signed personal APK uses package `in.kitty.voice`, version code 5, minimum API 21 and target API 35.

| Check | Result |
| --- | --- |
| Local commands, chat, follow-ups, cancellation and draft rules | 310 of 310 passed |
| Simulated Gemini and Sarvam requests and responses | 62 of 62 passed |
| Android 9, 11 and 15 via Robolectric | 11 tests on each version, 33 of 33 passed |
| APK certificate | Same signer as the supplied Kitty 1.1 APK |
| Signature and alignment | APK signing v1, v2 and v3 verified. ZIP alignment passed. |
| Icon | The packaged chat image matches the new transparent artwork export. Five legacy sizes and adaptive icon resources are present. |

The UI tests include a mock WhatsApp editor, a mock Messenger profile search and chat, draft and recipient changes, a simulated press on Send, and cancellation. They also cover chat history, separate new chats, YouTube result selection, voice keyboard insertion, call confirmation and conversation restart after silence. The preview images show the simulated Android 11 layout with test inputs. Test names and messages are never preloaded in the app.

A prior desktop diagnostic with the same wake-word model and grammar detected “Hey Kitty” in 3 of 5 synthetic voices and “Hello Kitty” in 5 of 5. There were 2 activations in 60 other clips, both in “Hello Kitty cat”. These small samples do not measure phone reliability. The Conversation switch starts listening without a wake word.

No live provider key, physical Vivo handset, real social account, carrier call, real message delivery, real YouTube playback or long-running battery test was used. Android screen controls depend on app versions, permissions, layout, language and the active window. Check the recipient and message before confirming.

## Delivered APK SHA-256

`04707ac292d8a831e171752b2d26cd187d0930092f70b74c9e840d268321e3c4`

## Signing certificate SHA-256

`0c27245d5d730ec95f92852cb11b05807ce99ae461f472c244512d2739366a0b`
