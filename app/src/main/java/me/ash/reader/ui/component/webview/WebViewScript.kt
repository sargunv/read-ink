package me.ash.reader.ui.component.webview

object WebViewScript {

    fun get(boldCharacters: Boolean) = """
const BR_WORD_STEM_PERCENTAGE = 0.7;
const MAX_FIXATION_PARTS = 4;
const FIXATION_LOWER_BOUND = 0
function highlightText(sentenceText) {
	return sentenceText.replace(/\p{L}+/gu, (word) => {
		const { length } = word;

		const brWordStemWidth = length > 3 ? Math.round(length * BR_WORD_STEM_PERCENTAGE) : length;

		const firstHalf = word.slice(0, brWordStemWidth);
		const secondHalf = word.slice(brWordStemWidth);
		var htmlWord = "<br-bold>";
        htmlWord += makeFixations(firstHalf);
        htmlWord += "</br-bold>";
        if (secondHalf.length) {
            htmlWord += "<br-edge>";
            htmlWord += makeFixations(secondHalf);
            htmlWord += "</br-edge>";
        }
		return htmlWord;
	});
}

function makeFixations(textContent) {
	const COMPUTED_MAX_FIXATION_PARTS = textContent.length >= MAX_FIXATION_PARTS ? MAX_FIXATION_PARTS : textContent.length;

	const fixationWidth = Math.ceil(textContent.length * (1 / COMPUTED_MAX_FIXATION_PARTS));

	if (fixationWidth === FIXATION_LOWER_BOUND) {
		return '<br-fixation fixation-strength="1">' + textContent + '</br-fixation>';
	}

	const fixationsSplits = new Array(COMPUTED_MAX_FIXATION_PARTS).fill(null).map((item, index) => {
		const wordStartBoundary = index * fixationWidth;
		const wordEndBoundary = wordStartBoundary + fixationWidth > textContent.length ? textContent.length : wordStartBoundary + fixationWidth;

		return `<br-fixation fixation-strength="` + (index + 1) + `">` + textContent.slice(wordStartBoundary, wordEndBoundary) + `</br-fixation>`;
	});

	return fixationsSplits.join('');
}

const IGNORE_NODE_TAGS = ['STYLE', 'SCRIPT', 'BR-SPAN', 'BR-FIXATION', 'BR-BOLD', 'BR-EDGE', 'SVG', 'INPUT', 'TEXTAREA'];
function parseNode(node) {
    if (!node?.parentElement?.tagName || IGNORE_NODE_TAGS.includes(node.parentElement.tagName)) {
        return;
    }
    
    if (node.nodeType === Node.TEXT_NODE && node.nodeValue.length) {
        try {
            const brSpan = document.createElement('br-span');
            brSpan.innerHTML = highlightText(node.nodeValue);
            if (brSpan.childElementCount === 0) return;
            node.parentElement.replaceChild(brSpan, node); // JiffyReader keeps the old element around, but we don't need it
        } catch (e) {
            console.error('Error parsing text node:', e);
        }
        return;
    }
    
    if (node.hasChildNodes()) [...node.childNodes].forEach(parseNode);
}

function setBold(enabled) {
    if (enabled) {
        document.body.setAttribute("br-mode", "on");
        [...document.body.childNodes].forEach(parseNode);
    } else {
        document.body.setAttribute("br-mode", "off");
    }
}

${if (boldCharacters) "setBold(true);" else ""}

// Read Ink: a tap on the page that is not on a link, an image or a video summons or dismisses the
// reader's chrome, as on the native renderer.
//
// Chromium's touch adjustment moves a finger's tap onto a nearby link, so a tap on plain text just
// beside a link arrives as a click on the link, at a point inside it. The touch itself is not
// adjusted: a click is only left to the link (or image...) it targets when the finger was really
// on it, and is otherwise taken as a tap on the page, at the finger's place.
//
// A tap that clears a text selection only clears it: it neither turns the page nor summons the
// chrome.
//
// Code blocks and tables are not tappable: their boxes span the column, so a tap on the paper
// beside a narrow table, or anywhere on a page that is mostly code, would neither turn the page
// nor summon the chrome (Paper 4.18 leaves only links and images out of the zones).
var INK_TAPPABLE = "a, img, .ink-video";
var inkTouch = null;
document.addEventListener("touchstart", function(event) {
    var touch = event.touches.length === 1 ? event.touches[0] : null;
    var selection = window.getSelection();
    inkTouch = touch ? {
        x: touch.clientX,
        y: touch.clientY,
        selecting: !!selection && !selection.isCollapsed
    } : null;
}, { capture: true, passive: true });
document.addEventListener("click", function(event) {
    var x = inkTouch ? inkTouch.x : event.clientX;
    var y = inkTouch ? inkTouch.y : event.clientY;
    var selecting = inkTouch ? inkTouch.selecting : false;
    inkTouch = null;
    var target = event.target;
    var tappable = target && target.closest ? target.closest(INK_TAPPABLE) : null;
    var under = document.elementFromPoint(x, y);
    if (tappable && under && tappable.contains(under)) return;
    if (tappable) {
        // Adjusted onto it: do not follow the link or open the image.
        event.preventDefault();
        event.stopPropagation();
        // The finger was on another link or image: leave it, rather than summon the chrome.
        if (under && under.closest && under.closest(INK_TAPPABLE)) return;
    }
    if (selecting) return;
    var width = Math.max(1, window.innerWidth);
    window.${JavaScriptInterface.NAME}.onPageTap(x / width);
}, true);

// Read Ink: where the page should end so that it ends on a whole line above the reader's footer
// (Paper 4.13), in CSS px from the top of the page, given the footer's top [limit] and the top of
// the visible page [top] (below the status bar's strip): the bottom of the last line of text (or
// image) that ends above the limit, plus a little room for descenders, but never into a line the
// limit cuts. A cut element that starts above the visible page, or that is taller than it, can
// never be shown whole, so it is not hidden. The limit itself when it cuts nothing; -1 while the
// page's fonts are still loading, as lines move when they arrive.
function inkPageEnd(limit, top) {
    if (document.fonts && document.fonts.status !== "loaded") return -1;
    var last = 0;
    var cutTop = Infinity;
    function consider(r) {
        if (r.height <= 0 || r.width <= 0) return;
        if (r.bottom <= limit) {
            if (r.bottom > last) last = r.bottom;
        } else if (r.top < limit && r.top >= top && r.height < limit - top && r.top < cutTop) {
            cutTop = r.top;
        }
    }
    var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
    var range = document.createRange();
    for (var node = walker.nextNode(); node; node = walker.nextNode()) {
        if (!node.nodeValue.trim()) continue;
        range.selectNodeContents(node);
        var rects = range.getClientRects();
        for (var i = 0; i < rects.length; i++) consider(rects[i]);
    }
    document.querySelectorAll("img, .ink-video, hr").forEach(function(el) {
        consider(el.getBoundingClientRect());
    });
    if (cutTop === Infinity) return limit;
    return Math.min(last + 4, cutTop);
}

// Read Ink: the page's lines, for turning pages on whole lines (Paper 4.18): each line of text, and
// each image, video slot and rule, as [top, bottom] in CSS px from the top of the page, in order,
// with boxes that overlap (an image beside text) merged into one. Null while the page's fonts are
// still loading, as lines move when they arrive.
//
// A text box spans its font's whole height, which at a tight line height reaches into the lines
// above and below, so text boxes are grouped into lines by where they start: a box that starts
// above the middle of the line before it is on that line (a word of it), and one that starts below
// starts a line of its own. Each line then ends where the next begins, if it reaches less than a
// quarter of a line into it; lines that overlap more are text side by side, and are merged.
function inkLines() {
    if (document.fonts && document.fonts.status !== "loaded") return null;
    inkFitImages();
    var scroll = window.scrollY;
    function box(r) {
        return r.height > 0 && r.width > 0 ? [r.top + scroll, r.bottom + scroll] : null;
    }
    function byTop(a, b) { return a[0] - b[0]; }
    var texts = [];
    var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
    var range = document.createRange();
    for (var node = walker.nextNode(); node; node = walker.nextNode()) {
        if (!node.nodeValue.trim()) continue;
        range.selectNodeContents(node);
        var rects = range.getClientRects();
        for (var i = 0; i < rects.length; i++) {
            var t = box(rects[i]);
            if (t) texts.push(t);
        }
    }
    texts.sort(byTop);
    var textLines = [];
    for (var j = 0; j < texts.length; j++) {
        var line = textLines.length ? textLines[textLines.length - 1] : null;
        if (line && texts[j][0] < (line[0] + line[1]) / 2) {
            if (texts[j][1] > line[1]) line[1] = texts[j][1];
        } else {
            textLines.push([texts[j][0], texts[j][1]]);
        }
    }
    var boxes = [];
    for (var k = 0; k < textLines.length; k++) {
        var prev = boxes.length ? boxes[boxes.length - 1] : null;
        var next = textLines[k];
        var overlap = prev ? prev[1] - next[0] : 0;
        if (overlap > 0 && overlap * 4 >= Math.min(prev[1] - prev[0], next[1] - next[0])) {
            // Not one line's font reaching into the next, but text side by side on other
            // baselines (table cells, a float): one line, never cut between them.
            if (next[1] > prev[1]) prev[1] = next[1];
        } else {
            if (overlap > 0) prev[1] = next[0];
            boxes.push([next[0], next[1]]);
        }
    }
    document.querySelectorAll("img, svg, canvas, .ink-video, hr").forEach(function(el) {
        var b = box(el.getBoundingClientRect());
        if (b) boxes.push(b);
    });
    boxes.sort(byTop);
    var lines = [];
    for (var m = 0; m < boxes.length; m++) {
        var last = lines.length ? lines[lines.length - 1] : null;
        if (last && boxes[m][0] < last[1]) {
            if (boxes[m][1] > last[1]) last[1] = boxes[m][1];
        } else {
            lines.push([boxes[m][0], boxes[m][1]]);
        }
    }
    return lines;
}

// Read Ink: while the reader turns pages, the style sheet scales an image too tall for a page down
// to fit one with its caption. An image that would then be narrower than 40% of its width (a tall
// infographic) is left at its width instead (class ink-tall), and shown a page at a time.
function inkFitImage(img) {
    var root = getComputedStyle(document.documentElement);
    var page = parseFloat(root.getPropertyValue("--ink-page-h"));
    var w = img.naturalWidth;
    var h = img.naturalHeight;
    if (!page || !w || !h) {
        img.classList.remove("ink-tall");
        return;
    }
    var room = page - $IMAGE_CAPTION_ROOM_PX;
    var box = img.parentElement ? img.parentElement.clientWidth : window.innerWidth;
    var width = Math.min(w, box);
    var tall = width * h / w > room && room * w / h < 0.4 * width;
    img.classList.toggle("ink-tall", tall);
}
function inkFitImages() {
    document.querySelectorAll("img").forEach(inkFitImage);
}
document.addEventListener("load", function(event) {
    if (event.target && event.target.tagName === "IMG") inkFitImage(event.target);
}, true);
"""

    /**
     * Read Ink: how much of a page an image scaled to fit one leaves for its margins and a caption
     * of two lines, in CSS px.
     */
    const val IMAGE_CAPTION_ROOM_PX = 72
}
