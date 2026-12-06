package pt.bombeiropt.banhostosquias

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Service(val date:String, val description:String, val price:String)
data class Appointment(val id:Long,val date:String,val time:String,val pet:String,val service:String)
private fun readAppointments(context:Context):MutableList<Appointment>{
 val raw=context.getSharedPreferences("petgest",0).getString("appointments","[]")?:"[]"
 return try { val a=JSONArray(raw); MutableList(a.length()){i->val o=a.getJSONObject(i);Appointment(o.optLong("id"),o.optString("date"),o.optString("time"),o.optString("pet"),o.optString("service"))} } catch(e:Exception){mutableListOf()}
}
private fun writeAppointments(context:Context,list:List<Appointment>){
 val a=JSONArray();list.forEach{a.put(JSONObject().put("id",it.id).put("date",it.date).put("time",it.time).put("pet",it.pet).put("service",it.service))}
 context.getSharedPreferences("petgest",0).edit().putString("appointments",a.toString()).apply()
}
data class PetRecord(
    val number:Int, val owner:String, val phone:String, val address:String,
    val pet:String, val breed:String, val sex:String, val chip:String,
    val photo:String, val notes:String, val services:List<Service>
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PetApp() }
    }
}

private fun loadRecords(context: Context): MutableList<PetRecord> {
    val raw = context.getSharedPreferences("petgest", Context.MODE_PRIVATE).getString("records", "[]") ?: "[]"
    return try {
        val arr = JSONArray(raw)
        MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val s = o.optJSONArray("services") ?: JSONArray()
            PetRecord(o.optInt("number"), o.optString("owner"), o.optString("phone"), o.optString("address"),
                o.optString("pet"), o.optString("breed"), o.optString("sex"), o.optString("chip"),
                o.optString("photo"), o.optString("notes"), List(s.length()) { j ->
                    val x=s.getJSONObject(j); Service(x.optString("date"),x.optString("description"),x.optString("price"))
                })
        }
    } catch (_: Exception) { mutableListOf() }
}
private fun saveRecords(context: Context, records: List<PetRecord>) {
    val arr=JSONArray()
    records.forEach { r ->
        val o=JSONObject().put("number",r.number).put("owner",r.owner).put("phone",r.phone)
            .put("address",r.address).put("pet",r.pet).put("breed",r.breed).put("sex",r.sex)
            .put("chip",r.chip).put("photo",r.photo).put("notes",r.notes)
        val ss=JSONArray(); r.services.forEach { ss.put(JSONObject().put("date",it.date).put("description",it.description).put("price",it.price)) }
        o.put("services",ss); arr.put(o)
    }
    context.getSharedPreferences("petgest",Context.MODE_PRIVATE).edit().putString("records",arr.toString()).apply()
}


private fun makeBackupJson(records: List<PetRecord>, appointments: List<Appointment>): String {
    val recordArray = JSONArray()
    records.forEach { r ->
        val services = JSONArray()
        r.services.forEach { item ->
            services.put(JSONObject().put("date", item.date).put("description", item.description).put("price", item.price))
        }
        recordArray.put(
            JSONObject().put("number", r.number).put("owner", r.owner).put("phone", r.phone)
                .put("address", r.address).put("pet", r.pet).put("breed", r.breed).put("sex", r.sex)
                .put("chip", r.chip).put("photo", r.photo).put("notes", r.notes).put("services", services)
        )
    }
    val appointmentArray = JSONArray()
    appointments.forEach { item ->
        appointmentArray.put(
            JSONObject().put("id", item.id).put("date", item.date).put("time", item.time)
                .put("pet", item.pet).put("service", item.service)
        )
    }
    return JSONObject().put("format", "banhos-tosquias").put("version", 1)
        .put("records", recordArray).put("appointments", appointmentArray).toString(2)
}

private fun parseBackupRecords(array: JSONArray): MutableList<PetRecord> =
    MutableList(array.length()) { i ->
        val o = array.getJSONObject(i)
        val services = o.optJSONArray("services") ?: JSONArray()
        PetRecord(
            o.optInt("number"), o.optString("owner"), o.optString("phone"), o.optString("address"),
            o.optString("pet"), o.optString("breed"), o.optString("sex"), o.optString("chip"),
            o.optString("photo"), o.optString("notes"),
            List(services.length()) { j ->
                val item = services.getJSONObject(j)
                Service(item.optString("date"), item.optString("description"), item.optString("price"))
            }
        )
    }

private fun parseBackupAppointments(array: JSONArray): MutableList<Appointment> =
    MutableList(array.length()) { i ->
        val o = array.getJSONObject(i)
        Appointment(o.optLong("id"), o.optString("date"), o.optString("time"), o.optString("pet"), o.optString("service"))
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetApp() {
    val context= LocalContext.current
    val records= remember { mutableStateListOf<PetRecord>().apply { addAll(loadRecords(context)) } }
    var selected by remember { mutableStateOf<PetRecord?>(null) }
    var editing by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var page by remember { mutableStateOf("Início") }
    val appointments=remember { mutableStateListOf<Appointment>().apply { addAll(readAppointments(context)) } }
    var backupStatus by remember { mutableStateOf("") }
    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                val output = requireNotNull(context.contentResolver.openOutputStream(uri))
                output.bufferedWriter().use { it.write(makeBackupJson(records, appointments)) }
            }.onSuccess { backupStatus = "Cópia de segurança guardada com sucesso." }
                .onFailure { backupStatus = "Não foi possível guardar a cópia de segurança." }
        }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val input = requireNotNull(context.contentResolver.openInputStream(uri))
                val root = JSONObject(input.bufferedReader().use { it.readText() })
                require(root.optString("format") == "banhos-tosquias") { "Ficheiro de cópia inválido." }
                val restoredRecords = parseBackupRecords(root.optJSONArray("records") ?: JSONArray())
                val restoredAppointments = parseBackupAppointments(root.optJSONArray("appointments") ?: JSONArray())
                records.clear()
                records.addAll(restoredRecords)
                appointments.clear()
                appointments.addAll(restoredAppointments)
                saveRecords(context, records)
                writeAppointments(context, appointments)
            }.onSuccess { backupStatus = "Dados recuperados com sucesso. A cópia escolhida substituiu os dados atuais." }
                .onFailure { backupStatus = "Não foi possível recuperar a cópia. Os dados atuais foram mantidos." }
        }
    }
    val filtered=records.filter { it.owner.contains(query,true) || it.pet.contains(query,true) || it.phone.contains(query,true) || it.number.toString()==query }
    MaterialTheme(colorScheme=lightColorScheme(
        primary=androidx.compose.ui.graphics.Color(0xFF123A67),
        onPrimary=androidx.compose.ui.graphics.Color.White,
        secondary=androidx.compose.ui.graphics.Color(0xFF18A9D6),
        background=androidx.compose.ui.graphics.Color(0xFFF2F6FB),
        surface=androidx.compose.ui.graphics.Color.White,
        onSurface=androidx.compose.ui.graphics.Color(0xFF132A45)
    )) {
        Scaffold(
            topBar={ TopAppBar(
                title={
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        AsyncImage(model="https://images.pexels.com/photos/31452622/pexels-photo-31452622/free-photo-of-portrait-of-a-smiling-siberian-husky-dog.jpeg?auto=compress&dpr=1&h=900&w=700", contentDescription="Fotografia realista de um Husky", modifier=Modifier.size(50.dp).clip(CircleShape), contentScale=androidx.compose.ui.layout.ContentScale.Crop, placeholder=painterResource(R.drawable.ic_husky_foreground), error=painterResource(R.drawable.ic_husky_foreground))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Banhos & Tosquias",fontWeight=FontWeight.Bold,color=Color.White)
                            Text("Cuidado, beleza e bem-estar",fontSize=12.sp,color=Color(0xFFD8E9F8))
                        }
                    }
                },
                actions={ IconButton(onClick={page="Sobre"}) { Icon(Icons.Default.Settings,"Definições",tint=Color.White) } },
                colors=TopAppBarDefaults.topAppBarColors(containerColor=Color(0xFF123A67),titleContentColor=Color.White,actionIconContentColor=Color.White)
            ) },
            floatingActionButton={ if((page=="Clientes" || page=="Animais") && !editing && selected==null) FloatingActionButton(onClick={selected=null;editing=true}) { Icon(Icons.Default.Add,"Novo registo") } },
            bottomBar={ if(!editing && selected==null) NavigationBar(containerColor=Color(0xFF0D2C51),contentColor=Color.White) {
                NavigationBarItem(selected=page=="Início",onClick={page="Início"},icon={Icon(Icons.Default.Home,null)},label={Text("Início")},colors=NavigationBarItemDefaults.colors(selectedIconColor=Color.White,selectedTextColor=Color.White,indicatorColor=Color(0xFF17639A),unselectedIconColor=Color(0xFFB9D1E6),unselectedTextColor=Color(0xFFB9D1E6)))
                NavigationBarItem(selected=page=="Clientes"||page=="Animais"||page=="Serviços"||page=="Comprovativos",onClick={page="Clientes"},icon={Icon(Icons.Default.Pets,null)},label={Text("Clientes")},colors=NavigationBarItemDefaults.colors(selectedIconColor=Color.White,selectedTextColor=Color.White,indicatorColor=Color(0xFF17639A),unselectedIconColor=Color(0xFFB9D1E6),unselectedTextColor=Color(0xFFB9D1E6)))
                NavigationBarItem(selected=page=="Marcações",onClick={page="Marcações"},icon={Icon(Icons.Default.CalendarMonth,null)},label={Text("Agenda")},colors=NavigationBarItemDefaults.colors(selectedIconColor=Color.White,selectedTextColor=Color.White,indicatorColor=Color(0xFF17639A),unselectedIconColor=Color(0xFFB9D1E6),unselectedTextColor=Color(0xFFB9D1E6)))
            } }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                if(editing) {
                    RecordEditor(initial=selected,nextNumber=(records.maxOfOrNull{it.number}?:0)+1,onCancel={editing=false},onSave={r->
                        val idx=records.indexOfFirst{it.number==r.number}
                        if(idx>=0) records[idx]=r else records.add(r)
                        saveRecords(context,records); editing=false; selected=r
                    },onDelete={r->records.remove(r);saveRecords(context,records);editing=false;selected=null})
                } else if(selected!=null) {
                    RecordDetails(record=selected!!,onBack={selected=null},onEdit={editing=true})
                } else if(page=="Início") {
                    HomeDashboard(records.size,appointments.size,onNavigate={destination->page=destination})
                } else if(page=="Clientes" || page=="Animais" || page=="Serviços" || page=="Comprovativos") {
                    Column(Modifier.fillMaxSize().padding(horizontal=16.dp, vertical=12.dp)) {
                        Card(
                            modifier=Modifier.fillMaxWidth(),
                            shape=RoundedCornerShape(22.dp),
                            colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primary)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Bem-vindo(a)",color=androidx.compose.ui.graphics.Color.White,fontSize=13.sp)
                                    Text(when(page){"Animais"->"Fichas dos animais";"Serviços"->"Histórico de serviços";"Comprovativos"->"Comprovativos de serviço";else->"Gestão de clientes"},color=Color.White,fontSize=21.sp,fontWeight=FontWeight.Bold)
                                    Text(when(page){"Comprovativos"->"Escolha uma ficha para consultar e imprimir";"Serviços"->"Consulte os serviços na ficha de cada animal";else->"${records.size} fichas registadas"},color=Color(0xFFD8E9F8),fontSize=12.sp)
                                }
                                Image(painterResource(R.drawable.ic_husky_foreground),contentDescription="Husky",modifier=Modifier.size(72.dp))
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            query,{query=it},Modifier.fillMaxWidth(),
                            placeholder={Text("Pesquisar cliente, telefone ou cão")},
                            leadingIcon={Icon(Icons.Default.Search,null)},
                            singleLine=true,
                            shape=RoundedCornerShape(16.dp)
                        )
                        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                            Text(when(page){"Animais"->"Os seus animais";"Serviços"->"Fichas com histórico";"Comprovativos"->"Selecionar ficha";else->"Os seus clientes"},fontWeight=FontWeight.Bold,fontSize=18.sp)
                            Spacer(Modifier.weight(1f))
                            Surface(shape=RoundedCornerShape(20.dp),color=MaterialTheme.colorScheme.secondaryContainer) {
                                Text("${filtered.size} fichas",Modifier.padding(horizontal=12.dp,vertical=6.dp),fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.primary)
                            }
                        }
                        if(filtered.isEmpty()) {
                            Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
                                Column(Modifier.fillMaxWidth().padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Pets,null,Modifier.size(38.dp),tint=MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.height(8.dp))
                                    Text(if(query.isBlank()) "Ainda não existem clientes" else "Não foram encontrados resultados",fontWeight=FontWeight.SemiBold)
                                    Text(if(query.isBlank()) "Toque no botão + para criar a primeira ficha." else "Experimente pesquisar por outro nome ou telefone.",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        } else {
                            LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=16.dp)) {
                                items(filtered,key={it.number}) { r ->
                                    Card(
                                        Modifier.fillMaxWidth().clickable { selected=r },
                                        shape=RoundedCornerShape(18.dp),
                                        elevation=CardDefaults.cardElevation(defaultElevation=2.dp),
                                        colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                                            Photo(r.photo,Modifier.size(76.dp))
                                            Spacer(Modifier.width(13.dp))
                                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                                                Text(r.pet.ifBlank{"Animal sem nome"},fontWeight=FontWeight.Bold,fontSize=17.sp,color=MaterialTheme.colorScheme.primary)
                                                Text(r.owner,fontSize=14.sp,fontWeight=FontWeight.Medium)
                                                Text("${r.breed.ifBlank{"Raça não indicada"}} · ${r.phone}",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("Cliente Nº ${r.number}",fontSize=11.sp,color=MaterialTheme.colorScheme.secondary,fontWeight=FontWeight.SemiBold)
                                            }
                                            Icon(Icons.Default.Pets,null,tint=MaterialTheme.colorScheme.secondary.copy(alpha=0.65f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if(page=="Relatórios") {
                    ReportsPage(records,appointments)
                } else if(page=="Cópia de Segurança") {
                    BackupPage(backupStatus,onExport={exportBackup.launch("Banhos-Tosquias-backup.json")},onImport={importBackup.launch(arrayOf("application/json","text/json","text/plain"))})
                } else if(page=="Sobre") {
                    InfoPage(page,onBack={page="Início"})
                } else {
                    AppointmentPage(appointments=appointments.toList(),onAdd={a->appointments.add(a);writeAppointments(context,appointments)},onDelete={a->appointments.removeAll{it.id==a.id};writeAppointments(context,appointments)},onBack={page="Início"})
                }
            }
        }
    }
}


@Composable
private fun HomeDashboard(recordCount:Int,appointmentCount:Int,onNavigate:(String)->Unit) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal=14.dp),
        verticalArrangement=Arrangement.spacedBy(13.dp),
        contentPadding=PaddingValues(top=12.dp,bottom=18.dp)
    ) {
        item {
            Card(
                Modifier.fillMaxWidth(),shape=RoundedCornerShape(28.dp),
                elevation=CardDefaults.cardElevation(defaultElevation=5.dp),
                colors=CardDefaults.cardColors(containerColor=Color(0xFF123A67))
            ) {
                Box(
                    Modifier.fillMaxWidth().height(252.dp)
                        .background(Brush.linearGradient(listOf(Color(0xFF071D38),Color(0xFF087EB8),Color(0xFF123A67))))
                ) {
                    Column(Modifier.align(Alignment.TopStart).padding(start=18.dp,top=18.dp).fillMaxWidth(0.44f)) {
                        Text("CUIDADO PROFISSIONAL",color=Color(0xFFBCEBFF),fontSize=10.sp,fontWeight=FontWeight.Bold)
                        Spacer(Modifier.height(7.dp))
                        Text("O melhor cuidado para cada patudo",color=Color.White,fontSize=17.sp,fontWeight=FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("Banhos, tosquias e bem-estar num só lugar.",color=Color(0xFFE2F2FF),fontSize=12.sp)
                    }
                    AsyncImage(model="https://images.pexels.com/photos/31452622/pexels-photo-31452622/free-photo-of-portrait-of-a-smiling-siberian-husky-dog.jpeg?auto=compress&dpr=1&h=900&w=700", contentDescription="Mascote fotográfica Husky", modifier=Modifier.align(Alignment.CenterEnd).padding(end=12.dp,top=5.dp).size(width=120.dp,height=172.dp).clip(RoundedCornerShape(24.dp)), contentScale=androidx.compose.ui.layout.ContentScale.Crop, placeholder=painterResource(R.drawable.ic_husky_foreground), error=painterResource(R.drawable.ic_husky_foreground))
                    Surface(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.91f).padding(bottom=13.dp),
                        shape=RoundedCornerShape(16.dp),color=Color(0xFFE7C18A),
                        border=BorderStroke(2.dp,Color(0xFF9A6B3C)),shadowElevation=5.dp
                    ) {
                        Column(Modifier.padding(horizontal=10.dp,vertical=5.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                            Text("Banhos & Tosquias",color=Color(0xFF102D55),fontFamily=FontFamily.Cursive,fontSize=25.sp,fontWeight=FontWeight.Bold)
                            Text("Cuidado, Beleza e Bem-Estar",color=Color(0xFF49331F),fontFamily=FontFamily.Cursive,fontSize=12.sp)
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Bem-vindo(a)!",fontWeight=FontWeight.Bold,fontSize=19.sp,color=Color(0xFF123A67))
                    Text("O que pretende fazer?",fontSize=12.sp,color=Color(0xFF64778B))
                }
                Surface(shape=RoundedCornerShape(14.dp),color=Color(0xFFE0F2FC)) {
                    Column(Modifier.padding(horizontal=10.dp,vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Text("$recordCount",fontWeight=FontWeight.Bold,color=Color(0xFF123A67),fontSize=17.sp)
                        Text("fichas",fontSize=10.sp,color=Color(0xFF45647E))
                    }
                }
            }
        }
        item { Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            DashboardTile(Modifier.weight(1f),"Clientes","Proprietários",Icons.Default.People,Color(0xFF1678B8)){onNavigate("Clientes")}
            DashboardTile(Modifier.weight(1f),"Animais","Fichas dos cães",Icons.Default.Pets,Color(0xFF18A9D6)){onNavigate("Animais")}
        } }
        item { Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            DashboardTile(Modifier.weight(1f),"Marcações","$appointmentCount na agenda",Icons.Default.CalendarMonth,Color(0xFF1678B8)){onNavigate("Marcações")}
            DashboardTile(Modifier.weight(1f),"Serviços","Histórico e valores",Icons.Default.ContentCut,Color(0xFF18A9D6)){onNavigate("Serviços")}
        } }
        item { Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            DashboardTile(Modifier.weight(1f),"Comprovativos","Consultar e imprimir",Icons.Default.ReceiptLong,Color(0xFF1678B8)){onNavigate("Comprovativos")}
            DashboardTile(Modifier.weight(1f),"Cópia de Segurança","Proteção dos dados",Icons.Default.CloudUpload,Color(0xFF18A9D6)){onNavigate("Cópia de Segurança")}
        } }
        item { Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            DashboardTile(Modifier.weight(1f),"Relatórios","Resumo da atividade",Icons.Default.BarChart,Color(0xFF1678B8)){onNavigate("Relatórios")}
            DashboardTile(Modifier.weight(1f),"Sobre","Informação da APP",Icons.Default.Info,Color(0xFF18A9D6)){onNavigate("Sobre")}
        } }
    }
}

@Composable
private fun DashboardTile(modifier:Modifier,title:String,subtitle:String,icon:ImageVector,accent:Color,onClick:()->Unit) {
    Card(
        modifier.clickable(onClick=onClick),shape=RoundedCornerShape(20.dp),
        elevation=CardDefaults.cardElevation(defaultElevation=3.dp),
        border=BorderStroke(1.dp,Color(0xFFDCE8F3)),
        colors=CardDefaults.cardColors(containerColor=Color.White)
    ) {
        Column(
            Modifier.fillMaxWidth().height(119.dp).padding(horizontal=7.dp,vertical=9.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center
        ) {
            Surface(shape=CircleShape,color=accent.copy(alpha=0.12f)) {
                Box(Modifier.size(45.dp),contentAlignment=Alignment.Center) {
                    Icon(icon,contentDescription=title,tint=accent,modifier=Modifier.size(29.dp))
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(title,color=Color(0xFF123A67),fontWeight=FontWeight.Bold,fontSize=13.sp,maxLines=2)
            Text(subtitle,color=Color(0xFF718399),fontSize=10.sp,maxLines=1)
        }
    }
}


@Composable
private fun BackupPage(status:String,onExport:()->Unit,onImport:()->Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFF123A67))) {
            Row(Modifier.padding(17.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("PROTEÇÃO DOS DADOS",color=Color(0xFFBCEBFF),fontSize=10.sp,fontWeight=FontWeight.Bold)
                    Text("Cópia de Segurança",color=Color.White,fontWeight=FontWeight.Bold,fontSize=21.sp)
                    Text("Guarde os dados dos clientes, animais, serviços e marcações.",color=Color(0xFFD8E9F8),fontSize=12.sp)
                }
                Icon(Icons.Default.CloudUpload,null,tint=Color.White,modifier=Modifier.size(48.dp))
            }
        }
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(17.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text("Guardar cópia",fontWeight=FontWeight.Bold,fontSize=17.sp,color=Color(0xFF123A67))
                Text("Exporta os seus registos para um ficheiro JSON que pode guardar no telemóvel, computador ou armazenamento externo.",fontSize=13.sp,color=Color(0xFF64778B))
                Button(onClick=onExport,Modifier.fillMaxWidth(),shape=RoundedCornerShape(13.dp)) {
                    Icon(Icons.Default.CloudDownload,null)
                    Spacer(Modifier.width(8.dp))
                    Text("Exportar cópia de segurança")
                }
                HorizontalDivider()
                Text("Recuperar dados",fontWeight=FontWeight.Bold,fontSize=17.sp,color=Color(0xFF123A67))
                Text("Selecione uma cópia criada nesta aplicação. A recuperação substitui os dados que estão atualmente guardados.",fontSize=13.sp,color=Color(0xFF64778B))
                OutlinedButton(onClick=onImport,Modifier.fillMaxWidth(),shape=RoundedCornerShape(13.dp)) {
                    Icon(Icons.Default.CloudUpload,null)
                    Spacer(Modifier.width(8.dp))
                    Text("Importar cópia de segurança")
                }
            }
        }
        if(status.isNotBlank()) {
            Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFFE5F4FB))) {
                Text(status,Modifier.padding(14.dp),color=Color(0xFF123A67),fontSize=13.sp)
            }
        }
        Text("A cópia fica num ficheiro escolhido por si. Não é enviada para a internet.",fontSize=12.sp,color=Color(0xFF687C90))
    }
}

@Composable
private fun ReportsPage(records:List<PetRecord>,appointments:List<Appointment>) {
    val serviceCount=records.sumOf{it.services.size}
    val total=records.flatMap{it.services}.sumOf{it.price.replace(",",".").toDoubleOrNull()?:0.0}
    Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(13.dp)) {
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFF123A67))) {
            Column(Modifier.padding(18.dp)) {
                Text("VISÃO GERAL",color=Color(0xFFBCEBFF),fontSize=11.sp,fontWeight=FontWeight.Bold)
                Text("Relatório da atividade",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
                Text("Resumo dos registos guardados nesta aplicação.",color=Color(0xFFD8E9F8),fontSize=12.sp)
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            MetricCard(Modifier.weight(1f),"Animais",records.size.toString(),Icons.Default.Pets)
            MetricCard(Modifier.weight(1f),"Marcações",appointments.size.toString(),Icons.Default.CalendarMonth)
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            MetricCard(Modifier.weight(1f),"Serviços",serviceCount.toString(),Icons.Default.ContentCut)
            MetricCard(Modifier.weight(1f),"Total registado",String.format(Locale.getDefault(),"%.2f €",total),Icons.Default.BarChart)
        }
        Text("Os valores correspondem apenas aos serviços registados nas fichas. Não são um relatório fiscal ou contabilístico.",fontSize=12.sp,color=Color(0xFF687C90))
    }
}
@Composable
private fun MetricCard(modifier:Modifier,title:String,value:String,icon:ImageVector) {
    Card(modifier,shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=Color.White)) {
        Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
            Icon(icon,null,tint=Color(0xFF18A9D6),modifier=Modifier.size(25.dp))
            Text(title,color=Color(0xFF667C91),fontSize=11.sp)
            Text(value,color=Color(0xFF123A67),fontSize=19.sp,fontWeight=FontWeight.Bold)
        }
    }
}
@Composable
private fun InfoPage(page:String,onBack:()->Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Spacer(Modifier.height(8.dp))
        Image(painterResource(R.drawable.ic_husky_foreground),"Mascote Husky",Modifier.size(116.dp))
        Text("Banhos & Tosquias",fontSize=25.sp,fontWeight=FontWeight.Bold,color=Color(0xFF123A67),fontFamily=FontFamily.Cursive)
        Text("Cuidado, Beleza e Bem-Estar",color=Color(0xFF18A9D6),fontWeight=FontWeight.SemiBold)
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(17.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("A sua ferramenta de gestão",fontWeight=FontWeight.Bold,fontSize=17.sp,color=Color(0xFF123A67))
                Text("Organize os dados dos proprietários e dos seus animais, acompanhe os serviços realizados, registe marcações e imprima comprovativos simples.",fontSize=13.sp,color=Color(0xFF64778B))
                HorizontalDivider()
                Text("Os dados são guardados localmente no dispositivo. Faça cópias de segurança regulares para evitar perder informação.",fontSize=13.sp,color=Color(0xFF64778B))
            }
        }
        TextButton(onClick=onBack){Text("Voltar ao início")}
    }
}

@Composable
fun AppointmentPage(appointments:List<Appointment>,onAdd:(Appointment)->Unit,onDelete:(Appointment)->Unit,onBack:()->Unit){
 var date by remember{mutableStateOf(SimpleDateFormat("dd/MM/yyyy",Locale.getDefault()).format(Date()))}
 var time by remember{mutableStateOf("10:00")}
 var pet by remember{mutableStateOf("")}
 var service by remember{mutableStateOf("Banho e tosquia")}
 Column(Modifier.fillMaxSize().padding(horizontal=16.dp, vertical=12.dp)){
  Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primary)){
   Column(Modifier.padding(16.dp)){
    Text("ORGANIZAÇÃO",fontSize=11.sp,fontWeight=FontWeight.Bold,color=androidx.compose.ui.graphics.Color(0xFFB9DDF2))
    Text("Agenda de marcações",fontSize=22.sp,fontWeight=FontWeight.Bold,color=androidx.compose.ui.graphics.Color.White)
    Text("Planeie os próximos cuidados dos seus clientes.",fontSize=13.sp,color=androidx.compose.ui.graphics.Color.White.copy(alpha=0.88f))
   }
  }
  Spacer(Modifier.height(14.dp))
  Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
   Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
    Text("Nova marcação",fontWeight=FontWeight.Bold,fontSize=17.sp,color=MaterialTheme.colorScheme.primary)
    OutlinedTextField(date,{date=it},Modifier.fillMaxWidth(),label={Text("Data (dd/mm/aaaa)")},singleLine=true,shape=RoundedCornerShape(13.dp))
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
     OutlinedTextField(time,{time=it},Modifier.weight(0.34f),label={Text("Hora")},singleLine=true,shape=RoundedCornerShape(13.dp))
     OutlinedTextField(pet,{pet=it},Modifier.weight(0.66f),label={Text("Animal / cliente")},singleLine=true,shape=RoundedCornerShape(13.dp))
    }
    OutlinedTextField(service,{service=it},Modifier.fillMaxWidth(),label={Text("Serviço")},singleLine=true,shape=RoundedCornerShape(13.dp))
    Button(onClick={onAdd(Appointment(System.currentTimeMillis(),date,time,pet,service));pet=""},Modifier.fillMaxWidth(),enabled=date.isNotBlank()&&time.isNotBlank()&&pet.isNotBlank(),shape=RoundedCornerShape(13.dp)){Icon(Icons.Default.Add,null);Spacer(Modifier.width(8.dp));Text("Guardar marcação")}
   }
  }
  Row(Modifier.fillMaxWidth().padding(vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
   Text("Próximas marcações",fontWeight=FontWeight.Bold,fontSize=18.sp)
   Spacer(Modifier.weight(1f))
   Text("${appointments.size}",color=MaterialTheme.colorScheme.secondary,fontWeight=FontWeight.Bold)
  }
  if(appointments.isEmpty()) {
   Text("Ainda não existem marcações.",Modifier.padding(12.dp),color=MaterialTheme.colorScheme.onSurfaceVariant)
  } else {
   LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(9.dp),contentPadding=PaddingValues(bottom=8.dp)){
    items(appointments.sortedWith(compareBy<Appointment>{it.date}.thenBy{it.time}),key={it.id}){a->
     Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
      Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
       Surface(shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.secondaryContainer){
        Column(Modifier.padding(horizontal=11.dp,vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally){
         Icon(Icons.Default.CalendarMonth,null,tint=MaterialTheme.colorScheme.primary)
         Text(a.time,fontWeight=FontWeight.Bold,fontSize=13.sp,color=MaterialTheme.colorScheme.primary)
        }
       }
       Spacer(Modifier.width(12.dp))
       Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
        Text(a.pet,fontWeight=FontWeight.Bold)
        Text(a.date,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
        Text(a.service,fontSize=13.sp)
       }
       IconButton(onClick={onDelete(a)}){Icon(Icons.Default.Delete,"Apagar",tint=MaterialTheme.colorScheme.error)}
      }
     }
    }
   }
  }
  TextButton(onClick=onBack,Modifier.align(Alignment.CenterHorizontally)){Text("Voltar aos clientes")}
 }
}

@Composable
fun Photo(uri:String, modifier:Modifier=Modifier) {
    if(uri.isNotBlank()) {
        val parsed= remember(uri) { runCatching { Uri.parse(uri) }.getOrNull() }
        if(parsed!=null) AsyncImage(model=parsed,contentDescription="Fotografia do cão",modifier=modifier.clip(RoundedCornerShape(12.dp)),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
        else PhotoPlaceholder(modifier)
    } else PhotoPlaceholder(modifier)
}
@Composable fun PhotoPlaceholder(modifier:Modifier=Modifier) {
    Surface(modifier.clip(RoundedCornerShape(12.dp)),color=MaterialTheme.colorScheme.secondaryContainer) {
        Box(contentAlignment=Alignment.Center) { Icon(Icons.Default.CameraAlt,"Fotografia",Modifier.padding(12.dp)) }
    }
}

@Composable
fun RecordEditor(initial:PetRecord?,nextNumber:Int,onCancel:()->Unit,onSave:(PetRecord)->Unit,onDelete:(PetRecord)->Unit) {
    val context=LocalContext.current
    var owner by remember(initial){mutableStateOf(initial?.owner?:"")}
    var phone by remember(initial){mutableStateOf(initial?.phone?:"")}
    var address by remember(initial){mutableStateOf(initial?.address?:"")}
    var pet by remember(initial){mutableStateOf(initial?.pet?:"")}
    var breed by remember(initial){mutableStateOf(initial?.breed?:"")}
    var sex by remember(initial){mutableStateOf(initial?.sex?:"")}
    var chip by remember(initial){mutableStateOf(initial?.chip?:"")}
    var photo by remember(initial){mutableStateOf(initial?.photo?:"")}
    var notes by remember(initial){mutableStateOf(initial?.notes?:"")}
    var services by remember(initial){mutableStateOf(initial?.services?: emptyList())}
    var serviceDate by remember{mutableStateOf(SimpleDateFormat("dd/MM/yyyy",Locale.getDefault()).format(Date()))}
    var serviceName by remember{mutableStateOf("")}
    var servicePrice by remember{mutableStateOf("")}
    val picker= rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if(uri!=null) photo=uri.toString() }
    Column(Modifier.fillMaxSize().imePadding().padding(16.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) { Text(if(initial==null)"Novo animal" else "Editar ficha",fontSize=22.sp,fontWeight=FontWeight.Bold); Spacer(Modifier.weight(1f)); TextButton(onClick=onCancel){Text("Cancelar")} }
        LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp),modifier=Modifier.weight(1f)) {
            item {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(104.dp).clickable { picker.launch("image/*") }) { Photo(photo,Modifier.fillMaxSize()) }
                    Spacer(Modifier.width(14.dp))
                    Column { Text("Fotografia do cão",fontWeight=FontWeight.Bold); Text("Toque para escolher uma fotografia",fontSize=12.sp) }
                }
                Spacer(Modifier.height(8.dp))
                Text("Nº de cliente: ${initial?.number?:nextNumber}",fontWeight=FontWeight.Bold)
                Field("Nome do proprietário",owner,{owner=it})
                Field("Telefone / telemóvel",phone,{phone=it},KeyboardType.Phone)
                Field("Morada",address,{address=it})
                Field("Nome do animal",pet,{pet=it})
                Field("Raça",breed,{breed=it})
                Text("Sexo",fontWeight=FontWeight.SemiBold)
                Row { listOf("Macho","Fêmea").forEach { v -> Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically){ RadioButton(sex==v,{sex=v});Text(v) } } }
                Field("Chip",chip,{chip=it},KeyboardType.Number)
                Field("Observações",notes,{notes=it})
                Spacer(Modifier.height(8.dp)); Text("Adicionar serviço",fontWeight=FontWeight.Bold,fontSize=18.sp)
                Field("Data (dd/mm/aaaa)",serviceDate,{serviceDate=it})
                Field("Designação",serviceName,{serviceName=it})
                Field("Preço (€)",servicePrice,{servicePrice=it},KeyboardType.Decimal)
                Button(onClick={
                    if(serviceName.isNotBlank()) { services=services+Service(serviceDate,serviceName,servicePrice); serviceName="";servicePrice="" }
                },enabled=serviceName.isNotBlank()) { Icon(Icons.Default.Add,null);Text("Adicionar à lista") }
                services.forEachIndexed { i,s ->
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text("${s.date} · ${s.description} · ${s.price} €",Modifier.weight(1f),fontSize=13.sp)
                        IconButton(onClick={services=services.filterIndexed{index,_->index!=i}}){Icon(Icons.Default.Delete,"Remover")}
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick={onSave(PetRecord(initial?.number?:nextNumber,owner,phone,address,pet,breed,sex,chip,photo,notes,services))},Modifier.fillMaxWidth(),enabled=owner.isNotBlank()&&pet.isNotBlank()) { Text("Guardar ficha") }
                if(initial!=null) TextButton(onClick={onDelete(initial)}) { Text("Eliminar ficha",color=MaterialTheme.colorScheme.error) }
            }
        }
    }
}
@Composable
fun Field(label:String,value:String,onChange:(String)->Unit,type:KeyboardType=KeyboardType.Text) {
    OutlinedTextField(value,onChange,Modifier.fillMaxWidth(),label={Text(label)},singleLine=label!="Morada"&&label!="Observações",keyboardOptions=KeyboardOptions(keyboardType=type))
}

@Composable
fun RecordDetails(record:PetRecord,onBack:()->Unit,onEdit:()->Unit) {
    val context = LocalContext.current
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal=16.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp),
        contentPadding=PaddingValues(top=10.dp,bottom=24.dp)
    ) {
        item {
            Row(verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick=onBack){Text("← Voltar")}
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick=onEdit,shape=RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.Edit,null);Spacer(Modifier.width(6.dp));Text("Editar ficha")
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primary)) {
                Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                    Photo(record.photo,Modifier.size(112.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text(record.pet.ifBlank{"Animal sem nome"},fontSize=23.sp,fontWeight=FontWeight.Bold,color=androidx.compose.ui.graphics.Color.White)
                        Text("Cliente Nº ${record.number}",fontSize=13.sp,color=androidx.compose.ui.graphics.Color(0xFFD8E9F8))
                        Text(record.breed.ifBlank{"Raça não indicada"},fontSize=14.sp,color=androidx.compose.ui.graphics.Color.White)
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("Dados do proprietário",fontWeight=FontWeight.Bold,fontSize=17.sp,color=MaterialTheme.colorScheme.primary)
                    Text("Nome: ${record.owner}")
                    Text("Telefone: ${record.phone}")
                    if(record.address.isNotBlank()) Text("Morada: ${record.address}")
                    HorizontalDivider()
                    Text("Dados do animal",fontWeight=FontWeight.Bold,fontSize=16.sp,color=MaterialTheme.colorScheme.primary)
                    Text("Sexo: ${record.sex.ifBlank{"Não indicado"}}")
                    Text("Microchip: ${record.chip.ifBlank{"Não indicado"}}")
                    if(record.notes.isNotBlank()) {
                        HorizontalDivider()
                        Text("Observações",fontWeight=FontWeight.Bold)
                        Text(record.notes)
                    }
                }
            }
        }
        item {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Histórico de serviços",fontSize=19.sp,fontWeight=FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("${record.services.size} registos",fontSize=12.sp,color=MaterialTheme.colorScheme.secondary)
            }
        }
        if(record.services.isEmpty()) {
            item {
                Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp)) {
                    Text("Ainda não existem serviços registados.",Modifier.padding(16.dp),color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(record.services.size) { index ->
                val s=record.services[index]
                Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(13.dp),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                            Text(s.description,fontWeight=FontWeight.SemiBold)
                            Text(s.date,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${s.price} €",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item {
            val total=record.services.sumOf{it.price.replace(",",".").toDoubleOrNull()?:0.0}
            Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.secondaryContainer)) {
                Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text("Total registado",fontWeight=FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(String.format(Locale.getDefault(),"%.2f €",total),fontSize=19.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            Button(onClick={printServiceReceipt(context,record)},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp)) {
                Text("Imprimir / Guardar PDF")
            }
        }
    }
}

private fun receiptEscape(value: String): String = value
    .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

private fun printServiceReceipt(context: Context, record: PetRecord) {
    val total = record.services.sumOf { it.price.replace(",", ".").toDoubleOrNull() ?: 0.0 }
    val rows = record.services.joinToString("") { s ->
        "<tr><td>${receiptEscape(s.date)}</td><td>${receiptEscape(s.description)}</td><td>${receiptEscape(s.price)} €</td></tr>"
    }
    val html = """
        <html><head><meta name="viewport" content="width=device-width, initial-scale=1">
        <style>body{font-family:Arial,sans-serif;padding:24px;color:#222}h2{margin-bottom:4px}
        p{margin:6px 0}table{width:100%;border-collapse:collapse;margin-top:18px}
        th,td{border-bottom:1px solid #ccc;padding:9px 5px;text-align:left}th{background:#eee}
        .total{text-align:right;font-size:18px;font-weight:bold;margin-top:20px}</style></head>
        <body><h2>Comprovativo de serviço</h2>
        <p>Cliente: ${receiptEscape(record.owner)}</p><p>Animal: ${receiptEscape(record.pet)}</p>
        <table><tr><th>Data</th><th>Serviço</th><th>Valor</th></tr>$rows</table>
        <p class="total">Total: ${String.format(Locale.US, "%.2f", total)} €</p></body></html>
    """.trimIndent()
    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String?) {
            val manager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            manager.print("Comprovativo-${record.number}",
                view.createPrintDocumentAdapter("Comprovativo-${record.number}"),
                PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
}
