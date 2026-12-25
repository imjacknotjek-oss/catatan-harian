package com.jackmiller.com
import android.content.Context
import android.net.Uri
import android.util.Base64
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

private val orange=Color(0xFFF47721); private val green=Color(0xFF279B68); private val blue=Color(0xFF3988D6)
private fun day()=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date())
private fun money(v:Long)=NumberFormat.getCurrencyInstance(Locale("id","ID")).format(v).substringBefore(",")
private fun number(s:String)=s.filter{it.isDigit()}.toLongOrNull()?:0L
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{App()}}}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun App(){
 val c=androidx.compose.ui.platform.LocalContext.current; val dao=remember{AppDatabase.get(c).records()}; val scope=rememberCoroutineScope()
 val all by dao.all().collectAsStateWithLifecycle(emptyList()); val today by dao.day(day()).collectAsStateWithLifecycle(emptyList())
 val inc by dao.income().collectAsStateWithLifecycle(0L); val out by dao.expense().collectAsStateWithLifecycle(0L); val balance=inc-out
 val prefs=remember{c.getSharedPreferences("prefs",Context.MODE_PRIVATE)}
 var tab by remember{mutableStateOf("Beranda")}; var dlg by remember{mutableStateOf("")}; var amount by remember{mutableStateOf("")}; var note by remember{mutableStateOf("")}
 var query by remember{mutableStateOf("")}; var category by remember{mutableStateOf("Semua")}; var dateFilter by remember{mutableStateOf("")}; var editing by remember{mutableStateOf<RecordEntity?>(null)}; var pendingDelete by remember{mutableStateOf<RecordEntity?>(null)}
 var km by remember{mutableStateOf("20")}; var efficiency by remember{mutableStateOf(prefs.getString("eff","40")?: "40")}; var price by remember{mutableStateOf(prefs.getString("price","10000")?: "10000")}
 var start by remember{mutableStateOf("22:30")}; var end by remember{mutableStateOf("05:30")}; var theme by remember{mutableStateOf(prefs.getString("theme","Simple Elegant")?: "Simple Elegant")}
 var qris by remember{mutableStateOf(prefs.getString("qris",null))}; var info by remember{mutableStateOf("")}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){u:Uri?-> if(u!=null) try{val f=File(c.filesDir,"qris-image");c.contentResolver.openInputStream(u)?.use{input->f.outputStream().use(input::copyTo)};qris=f.absolutePath;prefs.edit().putString("qris",qris).apply()}catch(_:Exception){info="Gagal menyimpan QRIS"}}
 val exportBackup=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){u:Uri?->if(u!=null)scope.launch{try{val qrisData=qris?.let{path->File(path).takeIf{it.exists()}?.readBytes()?.let{bytes->Base64.encodeToString(bytes,Base64.NO_WRAP)}}?:"";val json=backupJson(dao.snapshot(),theme,efficiency,price,qrisData);c.contentResolver.openOutputStream(u)?.bufferedWriter()?.use{it.write(json)};info="Backup berhasil disimpan."}catch(e:Exception){info="Backup gagal: ${e.message}"}}}
 val importBackup=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){u:Uri?->if(u!=null)scope.launch{try{val json=c.contentResolver.openInputStream(u)?.bufferedReader()?.use{it.readText()}?:error("File tidak dapat dibaca");val payload=parseBackup(json);val rows=payload.first;val settings=payload.second;dao.replaceAll(rows);theme=settings.optString("theme",theme);efficiency=settings.optString("efficiency",efficiency);price=settings.optString("price",price);prefs.edit().putString("theme",theme).putString("eff",efficiency).putString("price",price).apply();val encoded=settings.optString("qrisBase64","");if(encoded.isNotBlank()){val target=File(c.filesDir,"qris-image");target.writeBytes(Base64.decode(encoded,Base64.DEFAULT));qris=target.absolutePath;prefs.edit().putString("qris",qris).apply()}else{qris=null;prefs.edit().remove("qris").apply()};info="Restore berhasil: ${rows.size} catatan dan pengaturan dipulihkan."}catch(e:Exception){info="Restore gagal: ${e.message}"}}}
 val prayers=listOf("Subuh" to "04:35","Dzuhur" to "11:55","Ashar" to "15:20","Maghrib" to "17:55","Isya" to "19:08")
 val meals=listOf("Sarapan" to "07:00","Makan siang" to "12:30","Makan malam" to "19:00")
 val pd=today.count{it.type=="PRAYER"}; val md=today.count{it.type=="MEAL"}
 val accent=when(theme){"HyperOS"->Color(0xFFFF6A00);"LineageOS"->Color(0xFF2879C7);"Liquid Glass"->Color(0xFF657FBA);else->orange}; val page=when(theme){"HyperOS"->Color(0xFFFFF7F1);"LineageOS"->Color(0xFFF2F6FA);"Liquid Glass"->Color(0xFFF1F4FA);else->Color(0xFFF7F7F7)}
 MaterialTheme(colorScheme=lightColorScheme(primary=accent,secondary=green,background=page,surface=Color.White)){
 Scaffold(topBar={TopAppBar(title={Text("CATATAN HARIAN",fontWeight=FontWeight.Bold)},actions={Text(SimpleDateFormat("dd MMM • HH:mm",Locale("id","ID")).format(Date()),Modifier.padding(end=16.dp),color=orange)})},
 bottomBar={NavigationBar(containerColor=Color.White){listOf("Beranda" to Icons.Default.Home,"Keuangan" to Icons.Default.AccountBalanceWallet,"Aktivitas" to Icons.Default.CheckCircle,"Riwayat" to Icons.Default.History,"Pengaturan" to Icons.Default.Settings).forEach{(n,i)->NavigationBarItem(selected=tab==n,onClick={tab=n},icon={Icon(i,null)},label={Text(n)})}}}){pad->
 Column(Modifier.fillMaxSize().background(page).padding(pad).padding(horizontal=14.dp)){
 when(tab){
 "Beranda"->LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(vertical=12.dp)){
 item{Text(SimpleDateFormat("EEEE, dd MMMM yyyy",Locale("id","ID")).format(Date()),color=Color.Gray)}
 item{Card(shape=RoundedCornerShape(26.dp),colors=CardDefaults.cardColors(containerColor=accent),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(22.dp)){Text("TOTAL SALDO",color=Color.White);Text(money(balance),style=MaterialTheme.typography.headlineLarge,color=Color.White,fontWeight=FontWeight.Bold);Text("Tersimpan di perangkat",color=Color.White)}}}
 item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Stat("Masuk hari ini",money(today.filter{it.type=="INCOME"||it.type=="TOPUP"}.sumOf{it.amount}),green,Modifier.weight(1f));Stat("Keluar hari ini",money(today.filter{it.type=="EXPENSE"||it.type=="TRIP"}.sumOf{it.amount}),Color.Red,Modifier.weight(1f))}}
 item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Stat("Jarak hari ini","%.1f km".format(today.filter{it.type=="TRIP"}.sumOf{it.km}),blue,Modifier.weight(1f));Stat("Ibadah","$pd/5",green,Modifier.weight(1f));Stat("Makan","$md/3",Color(0xFFE0AE25),Modifier.weight(1f))}}
 item{Text("Aktivitas terbaru",fontWeight=FontWeight.Bold)};items(today.take(6)){RecordCard(it)}
 }
 "Keuangan"->LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(vertical=12.dp)){
 item{Stat("Saldo tersedia",money(balance),orange,Modifier.fillMaxWidth())}
 item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={dlg="INCOME";amount="";note=""},modifier=Modifier.weight(1f)){Text("＋ MASUK")};Button(onClick={dlg="EXPENSE";amount="";note=""},modifier=Modifier.weight(1f),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFD9534F))){Text("− KELUAR")}}}
 item{Text("Top Up QRIS",fontWeight=FontWeight.Bold)}
 item{Card(shape=RoundedCornerShape(22.dp)){Column(Modifier.fillMaxWidth().padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(if(qris==null)"Unggah foto QRIS DANA Bisnis" else "QRIS tersimpan di penyimpanan aplikasi")
 if(qris!=null){val bitmap=remember(qris){BitmapFactory.decodeFile(qris)?.asImageBitmap()};if(bitmap!=null)Image(bitmap=bitmap,contentDescription="QRIS pembayaran",modifier=Modifier.fillMaxWidth().heightIn(max=280.dp))else Text("File gambar QRIS tidak dapat dibuka",color=Color.Red)}
 OutlinedButton(onClick={picker.launch(arrayOf("image/*"))}){Text(if(qris==null)"Pilih foto QRIS" else "Ganti foto QRIS")};if(qris!=null)TextButton(onClick={File(qris!!).delete();qris=null;prefs.edit().remove("qris").apply()}){Text("Hapus foto")};Button(onClick={dlg="TOPUP";amount="";note=""},modifier=Modifier.fillMaxWidth()){Text("SAYA SUDAH BAYAR")};Text("Konfirmasi manual bukan bukti pembayaran otomatis. Pastikan dana benar-benar diterima sebelum menambah saldo.",style=MaterialTheme.typography.bodySmall,color=Color.Gray)}}}
 }
 "Aktivitas"->LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(vertical=12.dp)){
 item{Text("IBADAH HARIAN",fontWeight=FontWeight.Bold,color=green)};item{Text("Sholat hari ini: $pd/5")};item{LinearProgressIndicator(progress={pd/5f},modifier=Modifier.fillMaxWidth(),color=green)}
 items(prayers){(n,t)->CheckItem(n,t,today.any{it.type=="PRAYER"&&it.title==n}){scope.launch{val old=today.firstOrNull{it.type=="PRAYER"&&it.title==n};if(old!=null)dao.delete(old)else dao.add(RecordEntity(type="PRAYER",title=n,note="Jadwal $t",dayKey=day()))}}}
 item{Divider();Text("WAKTU MAKAN",fontWeight=FontWeight.Bold,color=Color(0xFFE0AE25))};item{Text("Makan hari ini: $md/3")};item{LinearProgressIndicator(progress={md/3f},modifier=Modifier.fillMaxWidth())}
 items(meals){(n,t)->CheckItem(n,t,today.any{it.type=="MEAL"&&it.title==n}){scope.launch{val old=today.firstOrNull{it.type=="MEAL"&&it.title==n};if(old!=null)dao.delete(old)else dao.add(RecordEntity(type="MEAL",title=n,note="Jadwal $t",dayKey=day()))}}}
 item{Divider();Text("CATAT TIDUR",fontWeight=FontWeight.Bold,color=blue)}
 item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(start,{start=it},label={Text("Mulai (HH:mm)")},modifier=Modifier.weight(1f));OutlinedTextField(end,{end=it},label={Text("Bangun (HH:mm)")},modifier=Modifier.weight(1f))}}
 item{Button(onClick={val mins=DailyCalculations.sleepMinutes(start,end);if(mins==null)info="Format waktu harus HH:mm dan durasi maksimal 24 jam" else scope.launch{dao.add(RecordEntity(type="SLEEP",title="Tidur",note=if(mins<360)"Kurang dari 6 jam" else "Cukup",amount=mins.toLong(),start=start,end=end,dayKey=day()))}},modifier=Modifier.fillMaxWidth()){Text("SIMPAN TIDUR")}}
 item{Text("PERJALANAN & BBM",fontWeight=FontWeight.Bold,color=blue)}
 item{OutlinedTextField(km,{km=it},label={Text("Jarak tempuh (KM)")},modifier=Modifier.fillMaxWidth())}
 item{OutlinedTextField(efficiency,{efficiency=it;prefs.edit().putString("eff",it).apply()},label={Text("Konsumsi (KM/L)")},modifier=Modifier.fillMaxWidth())}
 item{OutlinedTextField(price,{price=it;prefs.edit().putString("price",it).apply()},label={Text("Harga bensin/liter (Rp)")},modifier=Modifier.fillMaxWidth())}
 item{val d=km.toDoubleOrNull()?:0.0;val e=efficiency.toDoubleOrNull()?:0.0;val l=if(d>0&&e>0&&d.isFinite()&&e.isFinite())DailyCalculations.fuelLiters(d,e) else 0.0;val cost=(l*number(price)).toLong();Text("Kebutuhan: %.2f L • Biaya: %s".format(l,money(cost)),fontWeight=FontWeight.SemiBold);Button(onClick={if(d<=0||e<=0||cost<=0)info="Input perjalanan tidak valid" else if(cost>balance)info="Saldo tidak mencukupi" else scope.launch{dao.add(RecordEntity(type="TRIP",title="Perjalanan",note="BBM %.2f liter • %s".format(l,money(cost)),amount=cost,km=d,liters=l,dayKey=day()))}},modifier=Modifier.fillMaxWidth()){Text("SIMPAN PERJALANAN")}}
 }
 "Riwayat"->Column{OutlinedTextField(query,{query=it},label={Text("Cari aktivitas")},modifier=Modifier.fillMaxWidth());LazyRow(horizontalArrangement=Arrangement.spacedBy(4.dp)){items(listOf("Semua","INCOME","EXPENSE","TOPUP","TRIP","PRAYER","MEAL","SLEEP")){kind->AssistChip(onClick={category=kind},label={Text(kind)})}}
 OutlinedTextField(dateFilter,{dateFilter=it},label={Text("Filter tanggal (YYYY-MM-DD)")},modifier=Modifier.fillMaxWidth(),singleLine=true);LazyColumn(verticalArrangement=Arrangement.spacedBy(6.dp)){items(all.filter{(category=="Semua"||it.type==category)&&(query.isBlank()||it.title.contains(query,true)||it.note.contains(query,true))&&(dateFilter.isBlank()||it.dayKey.contains(dateFilter))}){r->Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){RecordCard(r)};IconButton(onClick={editing=r;amount=r.amount.toString();note=r.note;dlg="EDIT"}){Icon(Icons.Default.Edit,"Edit",tint=accent)};IconButton(onClick={pendingDelete=r}){Icon(Icons.Default.Delete,"Hapus",tint=Color.Red)}}}}
 }
 else->Column(verticalArrangement=Arrangement.spacedBy(10.dp),modifier=Modifier.padding(vertical=14.dp)){
 Text("TEMA APLIKASI",fontWeight=FontWeight.Bold);listOf("HyperOS","LineageOS","Liquid Glass","Simple Elegant").forEach{Row(verticalAlignment=Alignment.CenterVertically){RadioButton(theme==it,onClick={theme=it;prefs.edit().putString("theme",it).apply()});Text(it)}}
 Text("Mata uang: Rupiah (IDR)");Text("Konsumsi BBM dan harga bensin disimpan otomatis dari menu Aktivitas.")
 Text("Database Room tersimpan lokal dan tetap ada setelah aplikasi ditutup.")
 Button(onClick={exportBackup.launch("catatan-harian-backup.json")},modifier=Modifier.fillMaxWidth()){Text("EKSPOR BACKUP")}
 OutlinedButton(onClick={importBackup.launch(arrayOf("application/json","text/json"))},modifier=Modifier.fillMaxWidth()){Text("RESTORE BACKUP")}
 Text("Restore mengganti seluruh data lokal dengan isi file backup.",style=MaterialTheme.typography.bodySmall,color=Color.Gray)
 Button(onClick={dlg="CLEAR"},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Color.Red)){Text("HAPUS SELURUH DATA")}
 }
 }
 }
 }
 if(dlg=="EDIT"&&editing!=null)AlertDialog(onDismissRequest={dlg="";editing=null},title={Text("Edit catatan")},text={Column{OutlinedTextField(amount,{amount=it},label={Text("Jumlah (Rp)")});OutlinedTextField(note,{note=it},label={Text("Keterangan")})}},confirmButton={TextButton(onClick={val v=number(amount);if(v<0)info="Jumlah tidak valid" else{val old=editing!!;scope.launch{dao.update(old.copy(amount=v,note=note))};editing=null;dlg=""}}){Text("Simpan perubahan")}},dismissButton={TextButton(onClick={dlg="";editing=null}){Text("Batal")}})
 if(pendingDelete!=null)AlertDialog(onDismissRequest={pendingDelete=null},title={Text("Hapus catatan?")},text={Text("Catatan yang dipilih akan dihapus permanen.")},confirmButton={TextButton(onClick={val r=pendingDelete!!;scope.launch{dao.delete(r)};pendingDelete=null}){Text("Hapus",color=Color.Red)}},dismissButton={TextButton(onClick={pendingDelete=null}){Text("Batal")}})
 if(dlg in listOf("INCOME","EXPENSE","TOPUP"))AlertDialog(onDismissRequest={dlg=""},title={Text(when(dlg){"INCOME"->"Pemasukan";"EXPENSE"->"Pengeluaran";else->"Konfirmasi Top Up QRIS"})},text={Column{OutlinedTextField(amount,{amount=it},label={Text("Jumlah (Rp)")});OutlinedTextField(note,{note=it},label={Text("Keterangan")});if(dlg=="TOPUP")Text("Pastikan dana benar-benar diterima. Tombol ini hanya mencatat konfirmasi manual.",color=orange)}},confirmButton={TextButton(onClick={val v=number(amount);if(v<=0)info="Jumlah harus lebih dari nol" else if(dlg=="EXPENSE"&&v>balance)info="Saldo tidak mencukupi" else{val t=dlg;scope.launch{dao.add(RecordEntity(type=t,title=when(t){"INCOME"->"Pemasukan";"TOPUP"->"Top Up QRIS";else->"Pengeluaran"},note=note,amount=v,dayKey=day()))};dlg=""}}){Text("Simpan")}},dismissButton={TextButton(onClick={dlg=""}){Text("Batal")}})
 if(dlg=="CLEAR")AlertDialog(onDismissRequest={dlg=""},title={Text("Hapus seluruh data?")},text={Text("Semua catatan akan dihapus permanen.")},confirmButton={TextButton(onClick={scope.launch{dao.clear();dlg=""}}){Text("Hapus")}},dismissButton={TextButton(onClick={dlg=""}){Text("Batal")}})
 if(info.isNotBlank())AlertDialog(onDismissRequest={info=""},title={Text("Informasi")},text={Text(info)},confirmButton={TextButton(onClick={info=""}){Text("OK")}})
 }
}
@Composable private fun Stat(t:String,v:String,color:Color,m:Modifier=Modifier){Card(m,shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){Column(Modifier.padding(14.dp)){Text(t,color=Color.Gray,style=MaterialTheme.typography.labelMedium);Text(v,color=color,fontWeight=FontWeight.Bold)}}}
@Composable private fun CheckItem(t:String,time:String,done:Boolean,onClick:()->Unit){Card(shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth().clickable{onClick()}){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(t,fontWeight=FontWeight.SemiBold);Text(time,color=Color.Gray)};Checkbox(done,{onClick()})}}}
@Composable private fun RecordCard(r:RecordEntity){Card(shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(r.title,fontWeight=FontWeight.SemiBold);Text(r.note+" • "+SimpleDateFormat("dd MMM, HH:mm",Locale("id","ID")).format(Date(r.createdAt)),style=MaterialTheme.typography.bodySmall,color=Color.Gray)};if(r.amount>0)Text(money(r.amount),fontWeight=FontWeight.Bold,color=if(r.type=="INCOME"||r.type=="TOPUP")green else Color.Red)}}}

private fun backupJson(rows:List<RecordEntity>,theme:String,efficiency:String,price:String,qrisBase64:String):String {
 val root=JSONObject().put("format","catatan-harian-backup").put("version",2)
 val array=JSONArray()
 rows.forEach { r -> array.put(JSONObject().put("id",r.id).put("type",r.type).put("title",r.title).put("note",r.note).put("amount",r.amount).put("km",r.km).put("liters",r.liters).put("start",r.start).put("end",r.end).put("dayKey",r.dayKey).put("createdAt",r.createdAt)) }
 val settings=JSONObject().put("theme",theme).put("efficiency",efficiency).put("price",price).put("qrisBase64",qrisBase64)
 return root.put("settings",settings).put("records",array).toString(2)
}
private fun parseBackup(raw:String):Pair<List<RecordEntity>,JSONObject> {
 val root=JSONObject(raw)
 require(root.optString("format")=="catatan-harian-backup") { "Format backup tidak dikenal" }
 val array=root.getJSONArray("records")
 val rows=(0 until array.length()).map { i ->
  val o=array.getJSONObject(i)
  RecordEntity(type=o.getString("type"),title=o.getString("title"),note=o.optString("note"),amount=o.optLong("amount"),km=o.optDouble("km"),liters=o.optDouble("liters"),start=o.optString("start"),end=o.optString("end"),dayKey=o.getString("dayKey"),createdAt=o.optLong("createdAt",System.currentTimeMillis()))
 }
 return rows to root.optJSONObject("settings").orEmptyJson()
}
private fun JSONObject?.orEmptyJson():JSONObject=this?:JSONObject()
