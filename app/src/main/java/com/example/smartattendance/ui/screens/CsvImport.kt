package com.example.smartattendance.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.smartattendance.data.network.*
import java.time.LocalDate
import kotlinx.coroutines.*

private val service get()=RetrofitClient.apiService

internal fun intakeRows(text:String):List<Intake>{
    val lines=text.removePrefix("\uFEFF").lineSequence().filter{it.isNotBlank()}.toList()
    require(lines.size in 2..101 && lines.first().trim().lowercase()=="name,email,roll")
    return lines.drop(1).map{line->
        val fields=mutableListOf<String>()
        var quoted=false
        val field=StringBuilder()
        var i=0
        while(i<line.length){
            val c=line[i++]
            if(c=='"'){
                if(quoted && line.getOrNull(i)=='"'){field.append('"');i++}
                else quoted=!quoted
            }else if(c==','&&!quoted){require(fields.size<2);fields.add(field.toString().trim());field.clear()}
            else field.append(c)
        }
        fields.add(field.toString().trim())
        require(!quoted && fields.size==3 && fields.all{it.isNotBlank()})
        Intake(fields[0],fields[1],fields[2])
    }
}

@Composable
internal fun CsvImport(course:Long,refresh:()->Unit){
    val resolver=LocalContext.current.contentResolver
    var rows by remember{mutableStateOf(emptyList<Intake>())}
    var results by remember{mutableStateOf(emptyList<String>())}
    var status by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    val template=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->
        if(uri!=null)scope.launch{
            try{withContext(Dispatchers.IO){requireNotNull(resolver.openOutputStream(uri)).use{it.write("name,email,roll\r\n".toByteArray())}}
                status="Template saved."
            }catch(e:Exception){status="Unable to save template"}
        }
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{
            rows=emptyList();results=emptyList();busy=true
            try{
                val input=withContext(Dispatchers.IO){
                    requireNotNull(resolver.openInputStream(uri)).bufferedReader().use{reader->
                        val buffer=CharArray(65537)
                        var count=0
                        while(count<buffer.size){
                            val n=reader.read(buffer,count,buffer.size-count)
                            if(n<0)break
                            count+=n
                        }
                        require(count<buffer.size)
                        intakeRows(String(buffer,0,count))
                    }
                }
                results=service.roster(RosterInput(course,input,false))
                rows=input;status="Preview · Conflicts will be skipped. Check every row."
            }catch(e:Exception){status=if(e is IllegalArgumentException)"Use UTF-8 CSV with name,email,roll and 1–100 rows." else deskError(e)}
            finally{busy=false}
        }
    }
    Text("Bulk enrollment",style=MaterialTheme.typography.titleLarge)
    Text("Save an Excel sheet as UTF-8 CSV. Use name,email,roll with up to 100 students. New students use email activation on the sign-in screen.")
    OutlinedButton({template.launch("students.csv")},enabled=!busy){Text("Download template")}
    Button({picker.launch(arrayOf("*/*"))},enabled=!busy){Text("Choose CSV and preview")}
    if(busy)LinearProgressIndicator()
    Text(status)
    results.forEachIndexed{i,result->Text("${i+2}. "+result)}
    if(rows.isNotEmpty()&&!busy)ConfirmAction("Import valid rows","Create accounts and enroll valid students?"){
        busy=true
        scope.launch{
            try{results=service.roster(RosterInput(course,rows,true));rows=emptyList();status="Import results";refresh()}
            catch(e:Exception){status=deskError(e)}
            finally{busy=false}
        }
    }
}
