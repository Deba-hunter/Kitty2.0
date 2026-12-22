# Kitty 2.0

Personal Android build · in.kitty.voice · version code 5

Phone par APK kholo aur **Update** dabao. Kitty 1.1 ke isi signed build se update karte waqt purani app ko pehle mat hatao. Uninstall karne par local notes aur settings mit sakte hain. Source ZIP developer files ke liye hai.

## Chat aur voice

**Chat** mein apna sawaal likho aur arrow dabao. Bolne ke liye mic dabao. Pehle se koi contact ya sample message set nahi hai. Upar **+** par tap karke nayi chat shuru kar sakte ho. Isse current chat aur pending confirmation hat jaate hain. Alag se save kiye **Memory** notes reh jaate hain.

- Screen par aakhri 60 chat entries dikh sakti hain. Ye app ke chalne tak RAM mein hain. Chat band hone ke baad wapas chahiye toh zaroori baat Memory mein alag se save karo.
- Basic greeting, naam, time, date, battery aur simple hisaab ke liye API key nahi chahiye. Pichhle hisaab par “aur plus 5” jaise follow-up bhi de sakte ho.
- General knowledge, writing aur khule sawaalon ke liye **AI setup** mein apna provider connect karo. Pichhle AI reply ka context do minute tak usi provider ko bheja jaa sakta hai. Poora chat log upload nahi hota.
- **Chat → Conversation** on karke app badalne ke baad bhi bol sakte ho. Koi action karne se pehle phone unlock rakho. **Bas Kitty** ya notification ke **Stop** se mic band karo.

## Pehle ye 3 cheezein set karo

1. **Setup → Voice language → Hindi** chuno. Phir **Microphone** allow karo. Android 11 par Auto bhi Hindi se shuru hota hai. Odia bolne ke liye alag se Odia chun sakte ho.
2. Chat tab par **Screen controls** ya **Setup → Screen controls** kholo. Permission ki details padho aur agar theek lage toh **Agree & open** dabao. Android Accessibility mein **Kitty • Voice controls** on karke wapas aao. App mein Screen controls ke saamne On dikhna chahiye. Isse Kitty supported apps mein visible text padh aur buttons daba sakti hai. Setup se band kar sakte ho.
3. **Setup → Contacts** ki permission naam se WhatsApp chat kholne ke liye chahiye. **Quick send** shuru mein off hai. Pehle apni chat mein draft test karo. Agar purani app mein Quick send on tha, update ke baad uski setting check kar lo.

## Ek baar bolna hai

- **Chat → Conversation → Start** se seedha bolna shuru karo. Har jawab ke baad mic phir sunega. “Hey Kitty” dobara bolne ki zaroorat nahi hai.
- Wake word se shuru karna ho toh **Setup → Hey Kitty → Conversation** chuno. Pehli baar speech files ready hone do. “Hey Kitty” ya “Hello Kitty” bolo. “Bolo na” ke baad apna kaam bolo. Sirf ek command ke liye **Ek command** chuno.
- **“Bas Kitty”**, **“Mic band karo”** ya notification ka **Stop** chalta mic band karta hai. Active Conversation screen band karne par bhi rukti hai. Agar abhi sirf wake word ka wait ho raha hai toh notification ka Stop dabao.
- Phone unlocked rakho. Android background mein app launch ke liye notification par tap maang sakta hai. Microphone block hone, network error ya battery manager ke app band karne par Conversation ruk sakti hai. Permission check karke phir shuru karo.
- Ye turn-by-turn mode hai. Kitty ke bolte waqt, action chalte waqt ya speech engine dobara chalu hote waqt bolne se kuch shabd miss ho sakte hain. Music chalne par gaane ke shabd galat command ban sakte hain. YouTube active ho aur music detect ho tab pehle “Pause” bolo, phir doosra kaam bolo.

## WhatsApp aur Messenger

Phone par app install aur login hona chahiye. Hands-free Send ke liye pehle **Screen controls**, **Spoken replies** aur **Conversation** on karo. WhatsApp ke liye Contacts mein save hua naam bolo. Messenger par exact profile naam bolo.

| Apni baat kaise bolo | Kya hoga |
| --- | --- |
| WhatsApp pe [naam] ko likho [text] | Pehle draft khulega. |
| [naam] ko Messenger pe bhejo [text] | Kitty profile dhoondhkar chat aur message verify karegi. |
| [naam] ko WhatsApp pe message bhejna hai | “Kya likhun?” sunne ke baad apna message bolo. |
| Bhej do | Khuli chat ka draft check karke Send ki confirmation legi. |
| Haan | Agar chat, text aur Send button sahi rahe toh Send dabayegi. |
| Nahi | Pending request cancel hogi. |

Brackets ki jagah actual naam aur message bolo. Agar WhatsApp mein same naam ke kai contacts hain toh last digits sunkar sahi number chuno. India ka 10-digit mobile number +91 maana jaata hai. Messenger search mein ek jaisa naam ya alag layout mile toh chat khud kholo aur khaali message box select karke bolna shuru karo.

- **Quick send off** par “Haan” bolkar confirm karo. Agar Kitty ki screen par sawaal ho toh Haan button bhi hai. Notification ke bahar voice confirmation ke liye Conversation aur Spoken replies on rakho. Mic session ke bina app se naam aur message dene par screen badalne se pehle confirmation aa sakta hai.
- **Quick send on** par explicit “bhejo” ya “bhej do” chahiye. Pehchani hui chat, Kitty ka unchanged draft, wahi window aur ek clear Send button zaroori hain. Draft ki pehchaan 60 seconds ki hai. Chat ya text badalne par direct send rukega. “Likho” se sirf draft banta hai.
- Kisi ki bhi awaaz command de sakti hai. Quick send sirf trusted jagah par use karo. Screen ka layout, WhatsApp version aur contact ka dikhne wala naam badalne se helper ruk sakta hai. Agar confirm nahi hua toh pehle chat dekho. Dobara command dene par duplicate message jaa sakta hai. Button dabna delivery ki guarantee nahi hai.
- SMS aur Google Messages mein final Send khud dabao. Public posts, comments aur Like ke liye Quick send kaam nahi karta. App ko contacts ki taraf se reply karne ya background mein message bhejte rehne ke liye design nahi kiya gaya hai.

## YouTube

- “YouTube mein jaake koi gaana baja do” se Hindi songs ke results khulenge. Specific gaane ke liye “YouTube pe Rangabati baja do” ya “YouTube kholo aur Kesariya search karke play karo” bolo.
- Auto-selection ke liye YouTube app, internet aur Screen controls on rakho. Kitty dikh rahe results mein title, language aur video ke sanket match karti hai. Sponsored, Shorts aur playlist label pehchaan mein aaye toh skip karti hai. Agar saaf match na mile toh video khud chuno ya YouTube results khule rakhkar “Pehla video chalao” bolo.
- “YouTube pe Rangabati search karo” se sirf search hoga. Exact link ho toh command box mein **Play** ke baad YouTube ka watch ya youtu.be link paste karo.
- “Gaana pause karo”, “Resume”, “Next song” aur “Previous song” phone ke active media player ko request bhejte hain. Inka asar us app par depend karta hai.
- “Yaad rakho favourite song = Rangabati” ke baad “Mera favourite song chalao” try karo.

## Text type karna

WhatsApp mein chat ka khali message box select karo. Conversation on ho toh “Text mein type karo Main ghar aa gaya” bolo. Pehle se likhe hue draft ko Kitty replace nahi karegi. **Setup → Extra typing** Google Keep, Telegram aur Google Messages mein selected khali box ke liye hai.

Doosri app ke cursor par bolkar text jodne ke liye **Setup → Kitty Voice keyboard → Keyboards** se optional keyboard enable karo. Apni app mein normal text field kholo aur keyboard picker mein **Kitty Voice** chuno. **Speak** dabao aur sirf text bolo. Preview check karo, phir **Insert** dabao. Regular keyboard par lautne ke liye **Keyboard** dabao. “Bhej do” yahan sirf likha jaayega. Security fields, selected text ya badli hui field mein insertion roki ja sakti hai. Keyboard ko Android speech service chahiye.

## Gemini aur Sarvam

Bina AI key ke local commands, voice controls, WhatsApp drafts, playback requests aur memory use kar sakte ho. YouTube aur WhatsApp ko apni internet connection chahiye.

1. **Setup → Gemini assistant → Get key** se [Google AI Studio](https://aistudio.google.com/apikey) kholo. Apni alag API key banao. Kisi ke saath key share mat karo.
2. Kitty mein **Gemini assistant → Add key → Save & turn on** karo. **Test Gemini** se connection check karo. Google ke usage limits aur charges lag sakte hain.
3. “Gemini mujhe do line mein photosynthesis samjhao” try karo. Model sawaalon aur commands ko samajhne ke liye hai. Gemini ke suggest kiye action se pehle Kitty confirm karegi. Gemini khud Send authorize nahi kar sakta. WhatsApp ke liye upar diye seedhe commands bolo.

Gemini 3.1 Flash-Lite on karne par Sarvam chat off hoti hai. Saaras speech aur Sarvam ke Memory answers alag options hain. Key hatane ke liye Setup mein Gemini key ya Sarvam API key → Remove chuno.

## Privacy aur limits

Android speech service ya TTS engine network use kar sakte hain. Saaras on ho toh command audio Sarvam ko jaata hai. Conversation mein aas-paas ki baat bhi capture ho sakti hai. Gemini on ho toh AI ko bheje gaye sawaal, command aur app ka naam Google ko jaate hain. Typed chat aur voice mein usi AI ka pichhla reply do minute tak agle sawaal ke context ke liye use ho sakta hai. Screen ka text aur saved notes Gemini ko nahi bheje jaate. Sarvam ke Memory answers on karne par sawaal aur teen tak matching notes Sarvam ko jaate hain. Android 6+ par notes aur API keys Android Keystore ki madad se encrypted hain. Android 5 par notes private storage mein unencrypted hain aur keys save nahi hoti.

Password, OTP, banking info ya secret key mat bolo. Lock par private actions block hote hain. Purana optional SIM call assistant, Caller ID aur Direct calling Setup mein alag hain. Call announcements aas-paas ke log sun sakte hain. Phone, network, app version aur permissions ki wajah se har command har device par nahi chal sakti.

## Logo aur previews

Naya transparent logo `artwork/Kitty-Logo.png` mein hai. Android launcher, themed icon aur chat ke assets `app/src/main/res` mein hain. Android PNG sizes dobara banane ke liye ImageMagick 7 installed ho toh `bash tools/icons.sh` chala sakte ho. Build ke liye PNG files pehle se shamil hain. Preview folder mein Android 11 simulation ke screenshots hain.

## Source se build

Linux par JDK 21, Python 3.11+, Bash, zip, Android SDK Platform 35 aur Build Tools 35.0.0 use karo. Pehli run mein script pinned speech libraries aur model download karke checksum check karti hai.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
bash build.sh
bash test.sh
bash test-android.sh
```

APK build/Kitty.apk mein banegi. Apne build ke liye pehli baar .local mein nayi signing key banegi. Use private rakho. ZIP mein shared APK ki signing key, password ya koi AI key nahi hai. Alag key se banayi APK installed signed build ke upar update nahi hogi. Android tests optional hain aur pehli baar bade Robolectric downloads lete hain. Test results aur unki limits TESTS.md mein hain.

## References

- [Gemini model](https://aistudio.google.com/docs/models/gemini-3.1-flash-lite)
- [Sarvam chat API](https://docs.sarvam.ai/api-reference/chat/chat-completions-v1)
- [Gemini API](https://ai.google.dev/api/generate-content)
- [Android speech service](https://developer.android.com/reference/android/speech/SpeechRecognizer)
- [Android text input](https://developer.android.com/reference/android/view/inputmethod/InputConnection)
- [Android app actions](https://developer.android.com/guide/components/intents-common)
- [Sarvam speech](https://docs.sarvam.ai/api/api-guides-tutorials/speech-to-text/how-to/specify-language-codes)
