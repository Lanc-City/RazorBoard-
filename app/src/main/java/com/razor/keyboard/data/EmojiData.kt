package com.razor.keyboard.data

data class EmojiCategoryData(
    val title: String,
    val icon: String,
    val emojis: List<String>
)

object EmojiDataSource {

    val EMOJI_CATEGORIES: List<EmojiCategoryData> = listOf(
        EmojiCategoryData("Recents", "🕒", emptyList()),

        // 1. Smileys & Emotion
        EmojiCategoryData("Smileys", "😃", listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "🙃", "🫠", "😉", "😊", "😇",
            "🥰", "😍", "🤩", "😘", "😗", "☺️", "😚", "😙", "🥲", "😋", "😛", "😜", "🤪", "😝",
            "🤑", "🤗", "🫣", "🤭", "🫢", "🫡", "🤫", "🤐", "🤨", "😐", "😑", "😶", "🫥", "😶‍🌫️",
            "😏", "😒", "🙄", "😬", "😮‍💨", "🤥", "🫨", "😌", "😔", "😪", "🤤", "😴", "😷", "🤒",
            "🤕", "🤢", "🤮", "🤧", "🥵", "🥶", "🥴", "😵", "😵‍💫", "🤯", "🤠", "🥳", "🥸", "😎",
            "🤓", "🧐", "😕", "🫤", "😟", "🙁", "☹️", "😮", "😯", "😲", "😳", "🥺", "🥹", "😦",
            "😧", "📁", "😨", "😰", "😥", "😢", "😭", "😱", "😖", "😣", "😞", "😓", "😩", "😫",
            "🥱", "😤", "😡", "😠", "🤬", "😈", "👿", "💀", "☠️", "💩", "🤡", "👹", "👺", "👻",
            "👽", "👾", "🤖", "😺", "😸", "😹", "😻", "😼", "😽", "🙀", "😿", "😾", "🙈", "🙉",
            "🙊", "💋", "💌", "💘", "💝", "💖", "💗", "💓", "💞", "💕", "💟", "💔", "❤️‍🔥", "❤️‍🩹",
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🤎", "🖤", "🤍", "💯", "💢", "💥", "💫", "💦",
            "💨", "🕳️", "💬", "👁️‍🗨️", "🗨️", "🗯️", "💭", "💤"
        )),

        // 2. People & Body
        EmojiCategoryData("People", "👋", listOf(
            "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "🫳", "🫴", "🫷", "🫸", "👌", "🤌", "🤏",
            "✌️", "🤞", "🫰", "🤟", "🤘", "🤙", "👈", "👉", "👆", "🖕", "👇", "☝️", "🫵", "👍",
            "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌", "🫶", "👐", "🤲", "🤝", "🙏", "✍️", "💅",
            "🤳", "💪", "🦾", "🦿", "🦵", "🦶", "👂", "🦻", "👃", "🧠", "🫀", "🫁", "🦷", "🦴",
            "👀", "👁️", "👅", "👄", "🫦", "👶", "🧒", "👦", "👧", "🧑", "👱", "👨", "🧔", "👩",
            "🧓", "👴", "👵", "🙍", "🙎", "🙅", "🙆", "💁", "🙋", "🧏", "🙇", "🤦", "🤷", "👮",
            "🕵️", "💂", "👷", "🤴", "👸", "👳", "👲", "🧕", "🤵", "👰", "🤰", "🤱", "👼", "🎅",
            "🤶", "🦸", "🦹", "🧙", "🧚", "🧛", "🧜", "🧝", "🧞", "🧟", "💆", "💇", "🚶", "🏃",
            "💃", "🕺", "👯", "🧖", "🧗", "🧘", "🛀", "🛌", "👭", "👫", "👬", "🧑‍🤝‍🧑", "💏", "💑", "👪"
        )),

        // 3. Animals & Nature
        EmojiCategoryData("Animals", "🐻", listOf(
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐻‍❄️", "🐨", "🐯", "🦁", "🐮", "🐷",
            "🐽", "🐸", "🐵", "🐒", "🦍", "🦧", "🐔", "🐧", "🐦", "🐤", "🐣", "🐥", "🦆", "🦅",
            "🦉", "🦇", "🐺", "🐗", "🐴", "🦄", "🐝", "🪱", "🐛", "🦋", "🐌", "🐞", "🐜", "🪰",
            "🪲", "🪳", "🦟", "🦗", "🕷️", "🕸️", "🦂", "🐢", "🐍", "🦎", "🦖", "🦕", "🐙", "🦑",
            "🦐", "🦞", "🦀", "🐡", "🐠", "🐟", "🐬", "🐳", "🐋", "🦈", "🦭", "🐊", "🐅", "🐆",
            "🦓", "🐘", "🦛", "🦏", "🐪", "🐫", "🦒", "🦘", "🦬", "🐃", "🐂", "🐄", "🐎", "🐖",
            "🐏", "🐑", "🦙", "🐐", "🦌", "🐕", "🐩", "🦮", "🐕‍🦺", "🐈", "🐈‍⬛", "🐓", "🦃", "🦚",
            "🦜", "🦢", "🦩", "🕊️", "🐇", "🦝", "🦨", "🦡", "🦫", "🦦", "🦥", "🐁", "🐀", "🐿️",
            "🦔", "🐾", "🐉", "🐲", "🌵", "🎄", "🌲", "🌳", "🌴", "🪵", "🌱", "🌿", "☘️", "🍀",
            "🎍", "🪴", "🎋", "🍃", "🍂", "🍁", "🍄", "🌾", "💐", "🌷", "🌹", "🥀", "🌺", "🌸",
            "🌼", "🌻", "🌞", "🌝", "🌛", "🌜", "🌚", "🌕", "🌖", "🌗", "🌘", "🌑", "🌒", "🌓",
            "🌔", "🌙", "🌎", "🌍", "🌏", "🪐", "💫", "⭐️", "🌟", "✨", "⚡️", "☄️", "💥", "🔥",
            "🌪️", "🌈", "☀️", "🌤️", "⛅️", "🌥️", "☁️", "🌦️", "🌧️", "⛈️", "🌩️", "🌨️", "❄️", "☃️",
            "⛄️", "🌬️", "💨", "💧", "💦", "🫧", "☔️", "☂️", "🌊", "🌫️"
        )),

        // 4. Food & Drink
        EmojiCategoryData("Food", "🍔", listOf(
            "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🫐", "🍈", "🍒", "🍑", "🥭",
            "🍍", "🥥", "🥝", "🍅", "🥑", "🍆", "🥦", "🥬", "🥒", "🌶️", "🫑", "🌽", "🥕", "🫒",
            "🧄", "🧅", "🥔", "🍠", "🥐", "🥯", "🍞", "🥖", "🥨", "🧀", "🥚", "🍳", "🧈", "🥞",
            "🧇", "🥓", "🥩", "🍗", "🍖", "🦴", "🌭", "🍔", "🍟", "🍕", "🥪", "🥙", "🧆", "🌮",
            "🌯", "🫔", "🥗", "🥘", "🫕", "🥫", "🍝", "🍜", "🍲", "🍛", "🍣", "🍱", "🥟", "🦪",
            "🍤", "🍙", "🍚", "🍘", "🍥", "🥠", "🥮", "🍢", "🍡", "🍧", "🍨", "🍦", "🥧", "🧁",
            "🍰", "🎂", "🍮", "🍭", "🍬", "🍫", "🍿", "🍩", "🍪", "🌰", "🥜", "🍯", "🥛", "🍼",
            "☕️", "🫖", "🍵", "🧃", "🥤", "🧋", "🫗", "🍶", "🍺", "🍻", "🥂", "🍷", "🥃", "🍸",
            "🍹", "🧉", "🍾", "🧊", "🥄", "🍴", "🍽️", "🥣", "🥡", "🥢", "🧂"
        )),

        // 5. Travel & Places
        EmojiCategoryData("Travel", "🚗", listOf(
            "🚗", "🚕", "🚙", "🚌", "🚎", "🏎️", "🚓", "🚑", "🚒", "🚐", "🛻", "🚚", "🚛", "🚜",
            "🦯", "🦽", "🦼", "🛴", "🚲", "🛵", "🏍️", "🛺", "🚨", "🚔", "🚘", "🚖", "🛞", "🚠",
            "🚡", "🚂", "🚆", "🚇", "🚊", "🚉", "✈️", "🛫", "🛬", "🛩️", "🚀", "🛸", "🚁", "🛶",
            "⛵️", "🚤", "🛥️", "🛳️", "⛴️", "🚢", "⚓️", "🛟", "⛽️", "🚧", "🚦", "🚥", "🗺️", "🗿",
            "🗽", "🗼", "🏰", "🏯", "🏟️", "🎡", "🎢", "🎠", "⛲️", "🏖️", "🏝️", "🏜️", "🌋", "⛰️",
            "🏔️", "🗻", "🏕️", "⛺️", "🛖", "🏠", "🏡", "🏘️", "🏚️", "🏗️", "🏭", "🏢", "🏬", "🏣",
            "🏤", "🏥", "🏦", "🏨", "🏪", "🏫", "🏩", "💒", "🏛️", "⛪️", "🕌", "🛕", "🕍", "🕋",
            "⛩️", "🛤️", "🛣️", "🗾", "🎑", "🏞️", "🌅", "🌄", "🌠", "🎇", "🎆", "🌇", "🌆", "🏙️",
            "🌃", "🌌", "🌉", "🌁", "♨️"
        )),

        // 6. Activities
        EmojiCategoryData("Activities", "⚽", listOf(
            "⚽️", "🏀", "🏈", "⚾️", "🥎", "🎾", "🏐", "🏉", "🥏", "🎱", "🪀", "🏓", "🏸", "🏒",
            "🏑", "🥍", "🏏", "🪃", "🥅", "⛳️", "🪁", "🏹", "🎣", "🤿", "🥊", "🥋", "🎽", "🛹",
            "🛼", "🛷", "⛸️", "🥌", "🎿", "⛷️", "🏂", "🪂", "🏋️", "🤼", "🤸", "⛹️", "🤺", "🤾",
            "🏌️", "🏇", "🧘", "🏄", "🏊", "🤽", "🚣", "🧗", "🚵", "🚴", "🏆", "🥇", "🥈", "🥉",
            "🏅", "🎖️", "🏵️", "🎗️", "🎫", "🎟️", "🎪", "🤹", "🎭", "🩰", "🎨", "🎬", "🎤", "🎧",
            "🎼", "🎹", "🥁", "🪘", "🎷", "🎺", "🪗", "🎸", "🪕", "🎻", "🎲", "♟️", "🎯", "🎳",
            "🎮", "🎰", "🧩"
        )),

        // 7. Objects
        EmojiCategoryData("Objects", "💡", listOf(
            "📱", "📲", "💻", "⌨️", "🖥️", "🖨️", "🖱️", "🖲️", "🕹️", "🗜️", "💽", "💾", "💿", "📀",
            "📼", "📷", "📸", "📹", "🎥", "📽️", "🎞️", "📞", "☎️", "📟", "📠", "📺", "📻", "🎙️",
            "🎚️", "🎛️", "⏱️", "⏲️", "⏰", "🕰️", "⌛️", "⏳", "📡", "🔋", "🪫", "🔌", "💡", "🔦",
            "🕯️", "🪔", "🧯", "🛢️", "💸", "💵", "💴", "💶", "💷", "🪙", "💰", "💳", "💎", "⚖️",
            "🪜", "🧰", "🪛", "🔧", "🔨", "⚒️", "🛠️", "⛏️", "🪚", "🔩", "⚙️", "🪤", "🧱", "⛓️",
            "🧲", "🔫", "💣", "🧨", "🪓", "🔪", "🗡️", "⚔️", "🛡️", "🚬", "⚰️", "🪦", "⚱️", "🏺",
            "🔮", "📿", "🧿", "🪬", "💈", "💉", "🩸", "💊", "🩹", "🩺", "🩻", "🚪", "🛗", "🪞",
            "🪟", "🛏️", "🛋️", "🪑", "🚽", "🪠", "🚿", "🛁", "🧴", "🧷", "🧹", "🧺", "🧻", "🪣",
            "🧼", "🫧", "🪥", "🧽", "🛒", "📦", "🏷️", "📪", "📫", "📬", "📭", "📮", "📯", "📜",
            "📃", "📄", "📑", "🧾", "📊", "📈", "📉", "🗒️", "🗓️", "📅", "📆", "📇", "🗃️", "🗳️",
            "🗄️", "📋", "📁", "📂", "🗂️", "🗞️", "📰", "📓", "📕", "📗", "📘", "📙", "📚", "📖",
            "🔖", "🔗", "📎", "🖇️", "📐", "📏", "🧮", "📌", "📍", "✂️", "🖊️", "🖋️", "✒️", "🖌️",
            "🖍️", "📝", "✏️", "🔍", "🔎", "🔏", "🔐", "🔒", "🔓"
        )),

        // 8. Symbols
        EmojiCategoryData("Symbols", "🔣", listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🤎", "🖤", "🤍", "💔", "❤️‍🔥", "❤️‍🩹", "❣️", "💕",
            "💞", "💓", "💗", "💖", "💘", "💝", "💟", "☮️", "✝️", "☪️", "🕉️", "☸️", "✡️", "🔯",
            "🕎", "☯️", "☦️", "🛐", "⛎", "♈️", "♉️", "♊️", "♋️", "♌️", "♍️", "♎️", "♏️", "♐️",
            "♑️", "♒️", "♓️", "🆔", "⚛️", "🉑", "📴", "📳", "🈶", "🈚️", "🈸", "🈺", "🈷️", "✴️",
            "🆚", "💮", "🉐", "㊙️", "祝", "㊗️", "🈴", "🈵", "🈲", "🈳", "🈴", "🈹", "🈵", "🈸",
            "🈹", "🈺", "🈚️", "🈲", "🅰️", "🅱️", "🆎", "🆑", "🅾️", "🆘", "❌", "⭕️", "🛑", "⛔️",
            "📛", "🚫", "💯", "💢", "♨️", "🚷", "🚯", "🚳", "🚱", "🔞", "📵", "🚭", "❗️", "❕",
            "❓", "❔", "‼️", "⁉️", "🔅", "🔆", "〽️", "⚠️", "🚸", "⚜️", "🔱", "🔰", "♻️", "✅",
            "🈯️", "💹", "❇️", "✳️", "❎", "🌐", "💠", "Ⓜ️", "🈂️", "🏧", "🚾", "♿️", "🅿️", "🈳",
            "🈂️", "🛂", "🛃", "🛄", "🛅", "🚹", "🚺", "🚼", "🚻", "🚮", "🎦", "📶", "🈁", "🆖",
            "🆗", "🆙", "🆒", "🆕", "🆓", "0️⃣", "1️⃣", "2️⃣", "3️⃣", "4️⃣", "5️⃣", "6️⃣", "7️⃣",
            "8️⃣", "9️⃣", "🔟", "🔢", "#️⃣", "*️⃣", "⏏️", "▶️", "⏸️", "⏯️", "⏹️", "⏺️", "⏭️",
            "⏮️", "⏩", "⏪", "⏫", "⏬", "◀️", "🔼", "🔽", "➡️", "⬅️", "⬆️", "⬇️", "↗️", "↘️",
            "↙️", "↖️", "↕️", "↔️", "↪️", "↩️", "⤴️", "⤵️", "🔀", "🔁", "🔂", "🔄", "🔃", "🎵",
            "🎶", "➕", "➖", "➗", "✖️", "🟰", "♾️", "💲", "💱", "™️", "©️", "®️", "👁️‍🗨️", "🔚",
            "🔙", "🔛", "🔝", "🔜", "🔴", "🟠", "🟡", "🟢", "🔵", "🟣", "🟤", "⚫️", "⚪️", "🟥",
            "🟧", "🟨", "🟩", "🟦", "🟪", "🟫", "⬛️", "⬜️", "◼️", "◻️", "◾️", "◽️", "▪️", "▫️",
            "🔶", "🔷", "🔸", "🔹", "🔺", "🔻", "💠", "🔘", "🔳", "🔲"
        )),

        // 9. Flags
        EmojiCategoryData("Flags", "🚩", listOf(
            "🏁", "🚩", "🎌", "🏴", "🏳️", "🏳️‍🌈", "🏳️‍⚧️", "🏴‍☠️", "🇺🇸", "🇬🇧", "🇨🇦", "🇩🇪", "🇫🇷", "🇯🇵",
            "🇰🇷", "🇨🇳", "🇮🇳", "🇪🇸", "🇮🇹", "🇧🇷", "🇲🇽", "🇦🇺", "🇷🇺", "🇿🇦", "🇸🇪", "🇳🇱", "🇨🇭", "🇦🇹",
            "🇧🇪", "🇩🇰", "🇫🇮", "🇳🇴", "🇵🇱", "🇵🇹", "🇬🇷", "🇹🇷", "🇪🇬", "🇸🇦", "🇦🇪", "🇮🇱", "🇮🇷", "🇵🇰",
            "🇧🇩", "🇮🇩", "🇲🇾", "🇵🇭", "🇸🇬", "🇹🇭", "🇻🇳", "🇳🇿", "🇮🇪", "🇦🇷", "🇨🇱", "🇨🇴", "🇵🇪", "🇻🇪",
            "🇺🇦", "🇳🇬", "🇰🇪", "🇬🇭", "🇲🇦", "🇯🇲", "🇨🇺", "🇵🇷"
        ))
    )

    // Keyword index for lightning-fast search & inline suggestion strip matching
    private val keywordMapping: Map<String, List<String>> = mapOf(
        "smile" to listOf("😀", "😃", "😄", "😁", "😆", "😅", "😊", "🙂", "😉", "🥰", "😍", "🤩"),
        "happy" to listOf("😊", "🥳", "😄", "😁", "🎉", "✨", "🥰", "😍"),
        "glad" to listOf("😊", "😌", "😁", "🙌"),
        "laugh" to listOf("😂", "🤣", "😆", "😹", "😅"),
        "lol" to listOf("😂", "🤣", "😭", "💀"),
        "lmao" to listOf("😂", "🤣", "💀"),
        "omg" to listOf("😱", "😲", "🤯", "😳"),
        "cry" to listOf("😭", "😢", "😿", "😥", "🥺"),
        "sad" to listOf("😔", "😞", "😢", "😭", "🙁", "☹️", "🥺", "💔"),
        "love" to listOf("❤️", "🥰", "😍", "😘", "💖", "💕", "💞", "💓", "💗", "💘", "💝", "🫶"),
        "heart" to listOf("❤️", "🧡", "💛", "💚", "💙", "💜", "🤎", "🖤", "🤍", "💔", "❤️‍🔥", "❤️‍🩹", "💖", "💕"),
        "kiss" to listOf("😘", "😗", "😚", "😙", "💋"),
        "fire" to listOf("🔥", "❤️‍🔥", "💥", "⚡️"),
        "lit" to listOf("🔥", "🥳", "⚡️", "🪩"),
        "hot" to listOf("🔥", "🥵", "🌶️", "☀️"),
        "cool" to listOf("😎", "🥶", "🧊", "🆒"),
        "cold" to listOf("🥶", "❄️", "☃️", "⛄️", "🧊"),
        "snow" to listOf("❄️", "☃️", "⛄️", "🌨️"),
        "rain" to listOf("🌧️", "☔️", "⛈️", "💧"),
        "wink" to listOf("😉", "😜", "🫵"),
        "star" to listOf("⭐", "🌟", "✨", "💫", "🤩", "⭐️"),
        "sparkle" to listOf("✨", "🌟", "💫"),
        "party" to listOf("🥳", "🎉", "🎊", "🎈", "🍾", "🥂"),
        "birthday" to listOf("🎂", "🥳", "🎁", "🎈", "🎉"),
        "cake" to listOf("🎂", "🍰", "🧁"),
        "congrats" to listOf("🎉", "🥳", "👏", "🏆"),
        "win" to listOf("🏆", "🥇", "🎉", "💪"),
        "dog" to listOf("🐶", "🐕", "🦮", "🐕‍🦺", "🐩", "🐾"),
        "puppy" to listOf("🐶", "🐾", "🥺"),
        "cat" to listOf("🐱", "🐈", "🐈‍⬛", "😹", "😻", "😼", "😽", "🙀", "😿", "😾"),
        "car" to listOf("🚗", "🏎️", "🚙", "🚕", "🚘", "🚨"),
        "drive" to listOf("🚗", "🚙", "🛣️"),
        "fly" to listOf("✈️", "🛫", "🚀", "🦅"),
        "plane" to listOf("✈️", "🛫", "🛬"),
        "rocket" to listOf("🚀", "🛸", "✨"),
        "food" to listOf("🍔", "🍕", "🍟", "🌭", "🥪", "🌮", "🌯", "🍜", "🍣", "🍩", "🍪"),
        "pizza" to listOf("🍕", "🧀", "🇮🇹"),
        "burger" to listOf("🍔", "🍟", "🥤"),
        "taco" to listOf("🌮", "🌯", "🥑"),
        "coffee" to listOf("☕️", "🧋", "🍵"),
        "tea" to listOf("🍵", "🫖", "🧋"),
        "beer" to listOf("🍺", "🍻", "🥂"),
        "drink" to listOf("🥤", "🍺", "🍻", "🍷", "🍸", "🍹", "🧃", "☕️"),
        "water" to listOf("💧", "💦", "🌊", "🥤"),
        "money" to listOf("💰", "💵", "💸", "💳", "🪙", "🤑"),
        "rich" to listOf("💰", "🤑", "💎", "💵"),
        "hand" to listOf("👋", "🤚", "🖐️", "✋", "🖖", "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤙"),
        "hello" to listOf("👋", "😊", "🙌"),
        "hi" to listOf("👋", "😀", "🙂"),
        "bye" to listOf("👋", "✌️", "🫡"),
        "thumb" to listOf("👍", "👎"),
        "good" to listOf("👍", "👌", "✨", "🙌"),
        "great" to listOf("👍", "🙌", "🔥", "🎉"),
        "awesome" to listOf("🤩", "🔥", "🙌", "💯"),
        "nice" to listOf("👍", "😊", "👌", "✨"),
        "ok" to listOf("👌", "🆗", "👍"),
        "yes" to listOf("👍", "✅", "🙌", "💯"),
        "no" to listOf("👎", "❌", "🙅", "🚫"),
        "clap" to listOf("👏", "🙌", "🥳"),
        "pray" to listOf("🙏", "🥹", "✨"),
        "thanks" to listOf("🙏", "❤️", "😊", "💐"),
        "thank" to listOf("🙏", "💖", "🫶"),
        "please" to listOf("🙏", "🥺", "✨"),
        "sorry" to listOf("😔", "🙏", "🥺", "💔"),
        "sun" to listOf("☀️", "🌞", "🌅", "🌄", "🌤️"),
        "morning" to listOf("☀️", "🌅", "☕️", "👋"),
        "night" to listOf("🌙", "✨", "😴", "🛌"),
        "sleep" to listOf("😴", "💤", "🛌", "🌙"),
        "tired" to listOf("🥱", "😴", "😩", "☕️"),
        "moon" to listOf("🌙", "🌕", "🌖", "🌗", "🌘", "🌑", "🌝", "🌛"),
        "music" to listOf("🎵", "🎶", "🎧", "🎤", "🎸", "🎹", "🥁", "🎷"),
        "song" to listOf("🎶", "🎵", "🎤", "🎧"),
        "work" to listOf("💼", "💻", "⌨️", "🖥️", "📁"),
        "home" to listOf("🏠", "🏡", "🛋️", "❤️"),
        "house" to listOf("🏠", "🏡", "🏘️"),
        "school" to listOf("🏫", "📚", "✏️", "🎓"),
        "study" to listOf("📚", "📝", "💻", "☕️"),
        "time" to listOf("⏰", "⌚️", "⌛️", "🕒"),
        "flag" to listOf("🏁", "🚩", "🎌", "🏴", "🏳️", "🏳️‍🌈", "🇺🇸", "🇬🇧", "🇨🇦", "🇩🇪", "🇫🇷", "🇯🇵", "🇮🇳", "🇧🇷", "🇲🇽"),
        "phone" to listOf("📱", "📲", "☎️", "📞"),
        "call" to listOf("📞", "📱", "🤙"),
        "book" to listOf("📖", "📚", "📕", "📗", "📘", "📙"),
        "game" to listOf("🎮", "🕹️", "🎲", "🎯", "👾"),
        "play" to listOf("🎮", "⚽️", "🏀", "🎵"),
        "think" to listOf("🤔", "💭", "💡"),
        "idea" to listOf("💡", "✨", "🧠"),
        "angry" to listOf("😠", "😡", "🤬", "💢"),
        "mad" to listOf("😡", "😤", "🤬"),
        "scared" to listOf("😱", "😨", "😰", "👻"),
        "ghost" to listOf("👻", "💀", "🎃"),
        "robot" to listOf("🤖", "⚙️", "👾"),
        "alien" to listOf("👽", "🛸", "👾"),
        "fast" to listOf("⚡️", "🚀", "💨", "🏎️"),
        "hundred" to listOf("💯", "🔥"),
        "check" to listOf("✅", "☑️", "✔️")
    )

    enum class EmojiSkinTone(
        val label: String,
        val modifier: String,
        val swatchHex: Long
    ) {
        DEFAULT("Default", "", 0xFFFFCC33L),
        LIGHT("Light", "\uD83C\uDFFB", 0xFFFADCBCL),
        MEDIUM_LIGHT("Medium-Light", "\uD83C\uDFFC", 0xFFE0BB95L),
        MEDIUM("Medium", "\uD83C\uDFFD", 0xFFBF8F68L),
        MEDIUM_DARK("Medium-Dark", "\uD83C\uDFFE", 0xFF9B643DL),
        DARK("Dark", "\uD83C\uDFFF", 0xFF594539L)
    }

    private val SKIN_TONE_MODIFIERS = listOf(
        EmojiSkinTone.LIGHT.modifier,
        EmojiSkinTone.MEDIUM_LIGHT.modifier,
        EmojiSkinTone.MEDIUM.modifier,
        EmojiSkinTone.MEDIUM_DARK.modifier,
        EmojiSkinTone.DARK.modifier
    )

    private fun removeSkinToneModifiers(emoji: String): String {
        var result = emoji
        for (mod in SKIN_TONE_MODIFIERS) {
            if (result.contains(mod)) {
                result = result.replace(mod, "")
            }
        }
        return result
    }

    // Canonical bases (without variation selector U+FE0F) for human/people/hand emojis
    // that cleanly support Unicode Fitzpatrick skin tone modifiers.
    private val SKIN_TONE_CANONICAL_BASES: Map<String, String> = listOf(
        // Hands & gestures
        "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "🫳", "🫴", "🫷", "🫸",
        "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟", "🤘", "🤙", "👈", "👉", "👆",
        "🖕", "👇", "☝️", "🫵", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌",
        "🫶", "👐", "🤲", "🙏", "✍️", "💅", "🤳", "💪", "🦵", "🦶", "👂", "🦻", "👃",
        // People, faces, roles & actions
        "👶", "🧒", "👦", "👧", "🧑", "👱", "👨", "🧔", "👩", "🧓", "👴", "👵",
        "🙍", "🙎", "🙅", "🙆", "💁", "🙋", "🧏", "🙇", "🤦", "🤷",
        "👮", "🕵️", "💂", "👷", "🤴", "👸", "👳", "👲", "🧕", "🤵", "👰",
        "🤰", "🤱", "👼", "🎅", "🤶", "🦸", "🦹", "🧙", "🧚", "🧛", "🧜", "🧝",
        "💆", "💇", "🚶", "🏃", "💃", "🕺", "🧖", "🧗", "🧘", "🛀", "🛌",
        // Sports & activities involving people
        "🏋️", "🤸", "⛹️", "🤾", "🏌️", "🏇", "🏄", "🏊", "🤽", "🚣", "🚵", "🚴", "🤹"
    ).associateBy { it.replace("\uFE0F", "") }

    fun stripSkinTone(emoji: String): String {
        val withoutTone = removeSkinToneModifiers(emoji)
        val strippedVs = withoutTone.replace("\uFE0F", "")
        return SKIN_TONE_CANONICAL_BASES[strippedVs] ?: withoutTone
    }

    fun supportsSkinTone(emoji: String): Boolean {
        val normalized = removeSkinToneModifiers(emoji).replace("\uFE0F", "")
        return SKIN_TONE_CANONICAL_BASES.containsKey(normalized)
    }

    fun applySkinTone(emoji: String, tone: EmojiSkinTone): String {
        val normalized = removeSkinToneModifiers(emoji).replace("\uFE0F", "")
        val canonicalBase = SKIN_TONE_CANONICAL_BASES[normalized] ?: return emoji
        return if (tone == EmojiSkinTone.DEFAULT) {
            canonicalBase
        } else {
            // Standard Unicode rule: strip trailing U+FE0F before appending Fitzpatrick modifier
            canonicalBase.replace("\uFE0F", "") + tone.modifier
        }
    }

    fun getSkinToneVariants(emoji: String): List<String> {
        if (!supportsSkinTone(emoji)) return emptyList()
        return EmojiSkinTone.entries.map { tone -> applySkinTone(emoji, tone) }
    }

    data class EmojiKitchenMashup(
        val left: String,
        val right: String,
        val label: String,
        val badge: String,
        val tintArgb: Long
    ) {
        val fallbackText: String get() = "$left$right"
    }

    val EMOJI_KITCHEN_MASHUPS: List<EmojiKitchenMashup> = listOf(
        EmojiKitchenMashup("😀", "🔥", "Hyped", "✨", 0xFFFF6D00L),
        EmojiKitchenMashup("❤️", "✨", "Sparkle Love", "💫", 0xFFE91E63L),
        EmojiKitchenMashup("😂", "😭", "Tears of Joy", "💦", 0xFF00B0FFL),
        EmojiKitchenMashup("😎", "🚀", "Blast Off", "⚡️", 0xFF64D2FFL),
        EmojiKitchenMashup("🥳", "🎂", "Party Time", "🎉", 0xFFFFAB00L),
        EmojiKitchenMashup("🥶", "❄️", "Liquid Frost", "🧊", 0xFF00E5FFL),
        EmojiKitchenMashup("🥹", "🫶", "Heartfelt", "💖", 0xFFFF4081L),
        EmojiKitchenMashup("🤯", "💡", "Mind Blown", "⚡️", 0xFF7C4DFFL),
        EmojiKitchenMashup("🐶", "❤️", "Puppy Love", "🐾", 0xFFFF7043L),
        EmojiKitchenMashup("☕️", "💻", "Grind Mode", "🔥", 0xFF8D6E63L),
        EmojiKitchenMashup("👻", "🎃", "Spooky Mix", "🕯️", 0xFFFF9100L),
        EmojiKitchenMashup("🙏", "✨", "Blessed", "🌟", 0xFFFFD54FL),
        EmojiKitchenMashup("🍕", "🔥", "Hot Slice", "😋", 0xFFFF5252L),
        EmojiKitchenMashup("🎧", "🌙", "Night Vibes", "🎶", 0xFF536DFEL),
        EmojiKitchenMashup("🏆", "💯", "GOAT", "👑", 0xFFFFC400L),
        EmojiKitchenMashup("👾", "⚡️", "Cyber Arcade", "🕹️", 0xFF00E676L)
    )

    fun createCustomMashup(left: String, right: String): EmojiKitchenMashup {
        return EmojiKitchenMashup(
            left = left,
            right = right,
            label = "$left+$right",
            badge = "✨",
            tintArgb = 0xFF64D2FFL
        )
    }

    /**
     * Maps current typing prefix or keyword to relevant inline emoji suggestions
     * for display alongside text predictions on the suggestion strip.
     */
    fun getEmojiSuggestionsForPrefix(prefixOrWord: String, limit: Int = 2): List<String> {
        val q = prefixOrWord.trim().lowercase()
        if (q.length < 2) return emptyList()

        // 1. Exact keyword match gets top priority
        keywordMapping[q]?.let { exactList ->
            return exactList.take(limit)
        }

        // 2. Prefix match (e.g. "hap" -> happy emojis, "fir" -> fire emojis)
        val matched = LinkedHashSet<String>()
        val sortedKeys = keywordMapping.keys.filter { it.startsWith(q) }.sortedBy { it.length }
        for (key in sortedKeys) {
            keywordMapping[key]?.forEach { emoji ->
                matched.add(emoji)
                if (matched.size >= limit) return matched.toList()
            }
        }

        return matched.take(limit)
    }

    fun searchEmojis(query: String): List<String> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()

        val results = mutableSetOf<String>()

        // 1. Direct keyword match
        for ((k, emojis) in keywordMapping) {
            if (k.contains(q) || q.contains(k)) {
                results.addAll(emojis)
            }
        }

        // 2. Category title match
        for (category in EMOJI_CATEGORIES) {
            if (category.title.lowercase().contains(q)) {
                results.addAll(category.emojis.take(30))
            }
        }

        // 3. Fallback: if query matches any emoji directly
        for (category in EMOJI_CATEGORIES) {
            for (e in category.emojis) {
                if (e.contains(q)) {
                    results.add(e)
                }
            }
        }

        return results.toList()
    }
}
