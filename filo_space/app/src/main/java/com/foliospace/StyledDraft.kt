package com.foliospace

import androidx.compose.ui.unit.em
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue

// Keep the IME, selection, undo and accessibility in plain-text coordinates.
// Only convert to the existing portable note format at the persistence boundary.
private val strong = SpanStyle(fontWeight = FontWeight.SemiBold)
private val pairs = Regex("""\*\*([^\n]+?)\*\*""")
private val itemStart = Regex("""^(\s*)([0-9]{1,8}\. |[-•] )(.*)$""")
private val ordinal = Regex("""^\d{1,8}\. """)

internal fun withoutNumber(line:String)=line.replaceFirst(ordinal,"")
internal fun openDraft(raw:String,cursor:Int=Int.MAX_VALUE,numbered:Boolean=false):TextFieldValue {
    val text=if(numbered)raw.lines().mapIndexed{i,line->"${i+1}. "+withoutNumber(line)}.joinToString("\n") else raw
    val result=decodeRuns(text).compact()
    return TextFieldValue(result,TextRange(cursor.coerceIn(if(numbered)3 else 0,result.length)))
}

internal val formats=linkedMapOf(
    "Bold" to strong,
    "Italic" to SpanStyle(fontStyle=androidx.compose.ui.text.font.FontStyle.Italic),
    "Type" to SpanStyle(fontSize=1.32.em),
    "Strike" to SpanStyle(textDecoration=androidx.compose.ui.text.style.TextDecoration.LineThrough),
    "Quote" to SpanStyle(background=androidx.compose.ui.graphics.Color(0x55FFBE30)),
    "Code" to SpanStyle(fontFamily=androidx.compose.ui.text.font.FontFamily.Monospace,background=androidx.compose.ui.graphics.Color(0x228780A9))
)
private val tags=mapOf("Bold" to "**","Italic" to "i","Type" to "big","Strike" to "s","Quote" to "mark","Code" to "code")
private fun tag(key:String,close:Boolean=false)=if(key=="Bold")"**" else "<"+(if(close)"/" else "")+tags.getValue(key)+">"
private fun decodeRuns(text:String):AnnotatedString {
    if("**" !in text && '<' !in text)return AnnotatedString(text)
    val spans=mutableListOf<Triple<String,Int,Int>>()
    val remove=BooleanArray(text.length)
    for(k in formats.keys){
        val a=tag(k);val b=tag(k,true)
        if(a !in text)continue
        for(m in Regex(Regex.escape(a)+"([^\\n]+?)"+Regex.escape(b)).findAll(text)){
            val i=m.range.first;val j=m.range.last+1
            remove.fill(true,i,i+a.length);remove.fill(true,j-b.length,j)
            spans.add(Triple(k,i+a.length,j-b.length))
        }
    }
    val offsets=IntArray(text.length+1)
    return buildAnnotatedString{
        for(i in text.indices){if(!remove[i])append(text[i]);offsets[i+1]=length}
        for((k,a,b) in spans)if(offsets[b]>offsets[a])addStyle(formats.getValue(k),offsets[a],offsets[b])
    }
}
internal fun TextFieldValue.stylesHere()=formats.keys.filterTo(mutableSetOf()){key->
    annotatedString.spanStyles.any{it.item==formats[key] && it.start<=selection.min && it.end>=selection.max && (!selection.collapsed||selection.min>it.start)}
}
internal fun TextFieldValue.boldHere()="Bold" in stylesHere()
internal fun TextFieldValue.withBold(enabled:Boolean)=withFormat("Bold",enabled)
internal fun TextFieldValue.withFormat(key:String,enabled:Boolean):TextFieldValue{
    val a=selection.min;val b=selection.max
    if(a==b)return this
    val style=formats.getValue(key)
    return copy(annotatedString=buildAnnotatedString{
        append(text)
        for(r in annotatedString.spanStyles){
            if(r.item!=style||r.end<=a||r.start>=b)addStyle(r.item,r.start,r.end)
            else{
                if(r.start<a)addStyle(style,r.start,a)
                if(r.end>b)addStyle(style,b,r.end)
            }
        }
        if(enabled)addStyle(style,a,b)
    }.compact(),composition=null)
}
private fun AnnotatedString.compact():AnnotatedString{
    val src=this
    return buildAnnotatedString{
        append(src.text)
        for(style in formats.values){
            var a=-1;var b=-1
            for(r in src.spanStyles.filter{it.item==style && it.start<it.end}.sortedBy{it.start}){
                if(r.start>b){if(a>=0)addStyle(style,a,b);a=r.start}
                b=maxOf(b,r.end)
            }
            if(a>=0)addStyle(style,a,b)
        }
    }
}
internal fun TextFieldValue.stored(numbered:Boolean=false):String {
    val spans=annotatedString.spanStyles
    val encoded=if(spans.isEmpty())text else buildString{
        val changes=sortedMapOf<Int,MutableList<Pair<String,Boolean>>>()
        for(r in spans){
            val k=formats.entries.firstOrNull{it.value==r.item}?.key?:continue
            changes.getOrPut(r.start){mutableListOf()}.add(k to true)
            changes.getOrPut(r.end){mutableListOf()}.add(k to false)
        }
        changes.getOrPut(text.length){mutableListOf()}
        val active=mutableSetOf<String>()
        var start=0
        for((end,actions) in changes){
            val parts=text.substring(start,end).split('\n')
            for((i,part) in parts.withIndex()){
                if(i>0)append('\n')
                if(part.isEmpty())continue
                val keys=active.toList()
                for(k in keys)append(tag(k))
                append(part)
                for(k in keys.reversed())append(tag(k,true))
            }
            for((k,on) in actions)if(on)active.add(k) else active.remove(k)
            start=end
        }
    }
    return if(numbered)encoded.lines().joinToString("\n"){withoutNumber(it)} else encoded
}

private fun TextFieldValue.replaceStyled(start:Int,end:Int,insert:String,bold:Boolean,styles:Set<String> = if(bold)setOf("Bold") else emptySet()):TextFieldValue {
    val result=buildAnnotatedString {
        append(annotatedString.subSequence(0,start))

        append(insert)
        if(insert.isNotEmpty())for(key in styles)addStyle(formats.getValue(key),start,start+insert.length)
        append(annotatedString.subSequence(end,text.length))
    }
    return TextFieldValue(result,TextRange(start+insert.length))
}

internal fun TextFieldValue.typed(next:TextFieldValue,mode:Boolean?,lists:Boolean=true,styles:Set<String>?=null):TextFieldValue {
    if(text==next.text)return copy(selection=next.selection,composition=next.composition)
    val original=text
    val new=next.text
    val enter=lists && next.selection.collapsed && new.getOrNull(next.selection.end-1)=='\n' &&
        next.selection.end==selection.min+1 && new.length==original.length+1-(selection.max-selection.min)
    if(enter){
        val at=selection.min
        val begin=if(at==0)0 else original.lastIndexOf('\n',at-1)+1
        val parts=itemStart.matchEntire(original.substring(begin,at))?.groupValues
        if(parts!=null){
            if(parts[3].isBlank())return replaceStyled(begin,selection.max,"",false)
            val prefix=parts[2]
            val marker=prefix.substringBefore('.').toIntOrNull()?.let{"${it+1}. "}?:prefix
            return replaceStyled(at,selection.max,"\n"+parts[1]+marker,false)
        }
    }
    if(mode!=true && styles.isNullOrEmpty() && annotatedString.spanStyles.isEmpty())return next
    // Anchor the change to the IME cursor to disambiguate repeated characters.
    var start=0
    val added=new.length-original.length
    val candidate=next.selection.end-added
    val common=if(added>0 && selection.collapsed && selection.end==candidate)candidate
        else minOf(original.length,new.length,next.selection.max)
    while(start<common && original[start]==new[start])start++
    var a=original.length
    var b=new.length
    while(a>start && b>start && original[a-1]==new[b-1]){a--;b--}
    val keys=styles?:stylesHere().apply{if(mode==true)add("Bold") else if(mode==false)remove("Bold")}
    return next.copy(annotatedString=replaceStyled(start,a,new.substring(start,b),false,keys).annotatedString.compact())
}

internal fun TextFieldValue.prefixLines(prefix:String):TextFieldValue {
    val from=if(selection.min==0)0 else text.lastIndexOf('\n',selection.min-1)+1
    val end=if(selection.max>selection.min && text.getOrNull(selection.max-1)=='\n')selection.max-1 else selection.max
    val starts=listOf(from)+(from until end).filter{text[it]=='\n'}.map{it+1}
    val remove=starts.all{if(prefix=="1. ") ordinal.containsMatchIn(text.substring(it).substringBefore('\n')) else text.startsWith(prefix,it)}
    var out=this
    var a=selection.min
    var b=selection.max
    for(i in starts.indices.reversed()){
        val pos=starts[i]
        val old=if(prefix=="1. "||prefix=="• ")listPrefix.find(text,pos)?.takeIf{it.range.first==pos}?.value.orEmpty() else if(text.startsWith(prefix,pos))prefix else ""
        val fresh=if(remove)"" else if(prefix=="1. ")"${i+1}. " else prefix
        out=out.replaceStyled(pos,pos+old.length,fresh,false)
        fun map(x:Int)=if(x<pos)x else maxOf(pos+fresh.length,x+fresh.length-old.length)
        a=map(a);b=map(b)
    }
    return out.copy(selection=TextRange(a,b))
}

internal fun widgetStyled(raw:String):android.text.SpannableString{
    val draft=openDraft(raw)
    return android.text.SpannableString(draft.text).apply{
        for(span in draft.annotatedString.spanStyles)
            setSpan(when(span.item){
                strong->android.text.style.StyleSpan(android.graphics.Typeface.BOLD)
                formats["Italic"]->android.text.style.StyleSpan(android.graphics.Typeface.ITALIC)
                formats["Strike"]->android.text.style.StrikethroughSpan()
                formats["Type"]->android.text.style.RelativeSizeSpan(1.32f)
                formats["Quote"]->android.text.style.BackgroundColorSpan(0x55FFBE30)
                else->android.text.style.TypefaceSpan("monospace")
            },span.start,span.end,33)
    }
}

internal fun widgetStored(value:android.text.Spanned):String{
    val result=buildAnnotatedString{
        append(value.toString())
        for(span in value.getSpans(0,value.length,android.text.style.CharacterStyle::class.java)){
            val key=when(span){
                is android.text.style.StyleSpan->if(span.style==2)"Italic" else "Bold"
                is android.text.style.StrikethroughSpan->"Strike"
                is android.text.style.RelativeSizeSpan->"Type"
                is android.text.style.BackgroundColorSpan->"Quote"
                is android.text.style.TypefaceSpan->"Code"
                else->continue
            }
            addStyle(formats.getValue(key),value.getSpanStart(span),value.getSpanEnd(span))
        }
    }
    return TextFieldValue(result).stored()
}

private val listPrefix=Regex("""(?m)^(?:[0-9]{1,8}\. |[-•] )""")
internal fun activeList(value:TextFieldValue):String{
    val pos=value.selection.min
    val start=if(pos==0)0 else value.text.lastIndexOf('\n',pos-1)+1
    val marker=listPrefix.find(value.text.substring(start,minOf(start+11,value.text.length)))?:return ""
    return if(marker.value.first().isDigit())"Numbers" else "Bullets"
}
internal fun listMarkers(source:AnnotatedString,hue:androidx.compose.ui.graphics.Color):AnnotatedString{
    val matches=listPrefix.findAll(source.text)
    return buildAnnotatedString{
        var offset=0
        for(m in matches){
            append(source.subSequence(offset,m.range.first))
            pushStyle(SpanStyle(color=hue,fontWeight=FontWeight.SemiBold))
            append(if(m.value=="- ")"• " else m.value)
            pop()
            offset=m.range.last+1
        }
        append(source.subSequence(offset,source.length))
    }
}
