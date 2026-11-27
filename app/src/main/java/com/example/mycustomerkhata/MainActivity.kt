package com.example.mycustomerkhata

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telephony.SmsManager
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : androidx.activity.ComponentActivity() {
    data class Entry(val type: String, val amount: Double, val description: String, val date: String)
    data class Customer(val id: Long, var name: String, var phone: String, var photo: String = "", val entries: MutableList<Entry> = mutableListOf())
    private val customers = mutableListOf<Customer>()
    private var selectedId: Long? = null
    private var photoForCustomer: Long? = null
    private val prefs by lazy { getSharedPreferences("khata", MODE_PRIVATE) }
    private val photoPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && photoForCustomer != null) {
            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            customers.find { it.id == photoForCustomer }?.photo = uri.toString(); save(); showCustomer(selectedId)
        }
    }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun money(v: Double) = "₹" + String.format(Locale("en", "IN"), "%,.2f", v)
    private fun balance(c: Customer) = c.entries.sumOf { if (it.type == "DEBIT") it.amount else -it.amount }

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); load(); home() }
    private fun load() {
        try { val a = JSONArray(prefs.getString("customers", "[]")); for (i in 0 until a.length()) {
            val o=a.getJSONObject(i); val c=Customer(o.getLong("id"),o.getString("name"),o.optString("phone"),o.optString("photo")); val es=o.optJSONArray("entries") ?: JSONArray()
            for(j in 0 until es.length()){val e=es.getJSONObject(j);c.entries.add(Entry(e.getString("type"),e.getDouble("amount"),e.optString("description"),e.optString("date")))};customers.add(c)
        }} catch (_:Exception) {}
    }
    private fun save() { val a=JSONArray(); customers.forEach { c -> val o=JSONObject().put("id",c.id).put("name",c.name).put("phone",c.phone).put("photo",c.photo); val es=JSONArray();c.entries.forEach { es.put(JSONObject().put("type",it.type).put("amount",it.amount).put("description",it.description).put("date",it.date)) };o.put("entries",es);a.put(o) }; prefs.edit().putString("customers",a.toString()).apply() }
    private fun base(title:String): LinearLayout { val l=LinearLayout(this);l.orientation=LinearLayout.VERTICAL;l.setPadding(dp(16),dp(12),dp(16),dp(12));l.setBackgroundColor(0xFFF5F7F5.toInt()); val t=TextView(this);t.text=title;t.textSize=23f;t.setTextColor(0xFF155D40.toInt());t.setPadding(0,0,0,dp(10));l.addView(t);return l }
    private fun button(label:String, action:()->Unit): Button { val b=Button(this);b.text=label;b.setOnClickListener{action()};return b }
    private fun home() { selectedId=null; val root=base("My Customer Khata"); val total=customers.sumOf{balance(it)}; val summary=TextView(this);summary.text="Customers: ${customers.size}     Total outstanding: ${money(total)}";summary.textSize=16f;summary.setPadding(0,dp(8),0,dp(8));root.addView(summary);root.addView(button("+ Add Customer",::addCustomer));root.addView(button("Payment / UPI Settings",::settings));root.addView(button("Refresh",::home));val search=EditText(this);search.hint="Search name or mobile";root.addView(search);val list=LinearLayout(this);list.orientation=LinearLayout.VERTICAL;root.addView(list);fun fill(q:String){list.removeAllViews();customers.filter{it.name.contains(q,true)||it.phone.contains(q,true)}.sortedBy{it.name.lowercase()}.forEach{c->val b=Button(this);b.text="${c.name}  |  ${c.phone}\nOutstanding: ${money(balance(c))}";b.setOnClickListener{showCustomer(c.id)};list.addView(b)}};fill("");search.addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){fill(s?.toString()?:"")};override fun afterTextChanged(s:android.text.Editable?) {}});setContentView(root) }
    private fun addCustomer(){val box=LinearLayout(this);box.orientation=LinearLayout.VERTICAL;val name=EditText(this);name.hint="Customer name";val phone=EditText(this);phone.hint="Phone number";phone.inputType=3;box.addView(name);box.addView(phone);AlertDialog.Builder(this).setTitle("Add customer").setView(box).setPositiveButton("Save"){_,_->if(name.text.isNotBlank()){customers.add(Customer(System.currentTimeMillis(),name.text.toString().trim(),phone.text.toString().trim()));save();home()}else Toast.makeText(this,"Enter customer name",Toast.LENGTH_SHORT).show()}.setNegativeButton("Cancel",null).show() }
    private fun showCustomer(id:Long?){val c=customers.find{it.id==id}?:return;selectedId=c.id;val root=base(c.name);val photo=ImageView(this);photo.layoutParams=LinearLayout.LayoutParams(dp(100),dp(100));photo.scaleType=ImageView.ScaleType.CENTER_CROP;try{if(c.photo.isNotEmpty())photo.setImageURI(Uri.parse(c.photo))}catch(_:Exception){};root.addView(photo);root.addView(TextView(this).apply{text.text="${c.phone}\nOutstanding: ${money(balance(c))}";textSize=18f});root.addView(button("Add / Change Photo"){photoForCustomer=c.id;photoPicker.launch(arrayOf("image/*"))});root.addView(button("Add Debit"){transaction(c,"DEBIT")});root.addView(button("Add Credit / Payment"){transaction(c,"CREDIT")});root.addView(button("Collect via UPI"){pay(c)});root.addView(button("Edit customer details"){editCustomer(c)});root.addView(button("Delete customer"){AlertDialog.Builder(this).setTitle("Delete ${c.name}?").setMessage("This will permanently delete this customer's entries from this phone.").setPositiveButton("Delete"){_,_->customers.remove(c);save();home()}.setNegativeButton("Cancel",null).show()});root.addView(button("Back"){home()});val history=TextView(this);history.text="TRANSACTION HISTORY\n\n"+c.entries.asReversed().joinToString("\n\n"){ "${it.date} • ${it.type} ${money(it.amount)}\n${it.description}" }.ifEmpty{"No entries yet"};history.textSize=15f;history.setPadding(0,dp(10),0,dp(10));root.addView(history);setContentView(root) }
    private fun editCustomer(c:Customer){val box=LinearLayout(this);box.orientation=1;val n=EditText(this);n.setText(c.name);val p=EditText(this);p.setText(c.phone);p.hint="Phone";box.addView(n);box.addView(p);AlertDialog.Builder(this).setTitle("Edit customer").setView(box).setPositiveButton("Save"){_,_->c.name=n.text.toString().trim();c.phone=p.text.toString().trim();save();showCustomer(c.id)}.setNegativeButton("Cancel",null).show()}
    private fun transaction(c:Customer,type:String){val box=LinearLayout(this);box.orientation=1;val amount=EditText(this);amount.hint="Amount (₹)";amount.inputType=8194;val desc=EditText(this);desc.hint="Description";val date=EditText(this);date.setText(SimpleDateFormat("dd-MM-yyyy",Locale.getDefault()).format(Date()));date.hint="Date";box.addView(amount);box.addView(desc);box.addView(date);AlertDialog.Builder(this).setTitle(type+" entry").setView(box).setPositiveButton("Save"){_,_->val v=amount.text.toString().toDoubleOrNull();if(v!=null&&v>0){c.entries.add(Entry(type,v,desc.text.toString(),date.text.toString()));save();showCustomer(c.id);sendSms(c,type,v,desc.text.toString(),date.text.toString())}else Toast.makeText(this,"Enter a valid amount",Toast.LENGTH_SHORT).show()}.setNegativeButton("Cancel",null).show() }
    private fun sendSms(c:Customer,type:String,amount:Double,desc:String,date:String){if(c.phone.isBlank()){Toast.makeText(this,"Customer phone number missing; SMS not sent",Toast.LENGTH_LONG).show();return};if(checkSelfPermission(Manifest.permission.SEND_SMS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(arrayOf(Manifest.permission.SEND_SMS),77);Toast.makeText(this,"SMS permission required. Entry saved; SMS was not sent.",Toast.LENGTH_LONG).show();return};val text="Dear ${c.name}, ${money(amount)} ${type} added to your account. Details: ${desc.ifBlank{"-"}}. Date: $date. Outstanding balance: ${money(balance(c))}.";try{SmsManager.getDefault().sendTextMessage(c.phone,null,text,null,null);Toast.makeText(this,"SMS sent",Toast.LENGTH_SHORT).show()}catch(e:Exception){Toast.makeText(this,"SMS failed: ${e.message}",Toast.LENGTH_LONG).show()} }
    private fun settings(){val box=LinearLayout(this);box.orientation=1;val upi=EditText(this);upi.hint="Your UPI ID (e.g. name@upi)";upi.setText(prefs.getString("upi",""));val payee=EditText(this);payee.hint="Payee / account name";payee.setText(prefs.getString("payee",""));box.addView(payee);box.addView(upi);AlertDialog.Builder(this).setTitle("Payment settings").setMessage("Direct UPI payments open a payment app. Payment must be verified by you before marking a ledger credit.").setView(box).setPositiveButton("Save"){_,_->prefs.edit().putString("upi",upi.text.toString().trim()).putString("payee",payee.text.toString().trim()).apply();home()}.setNegativeButton("Cancel",null).show() }
    private fun pay(c:Customer){val id=prefs.getString("upi","").orEmpty();if(id.isBlank()){Toast.makeText(this,"Please add your UPI ID in Payment Settings first",Toast.LENGTH_LONG).show();settings();return};val uri=Uri.parse("upi://pay").buildUpon().appendQueryParameter("pa",id).appendQueryParameter("pn",prefs.getString("payee",c.name)).appendQueryParameter("am",String.format(Locale.US,"%.2f",balance(c).coerceAtLeast(0.0))).appendQueryParameter("cu","INR").appendQueryParameter("tn","Payment for ${c.name}").build();try{startActivity(Intent(Intent.ACTION_VIEW,uri))}catch(_:Exception){Toast.makeText(this,"No UPI app found on phone",Toast.LENGTH_LONG).show()} }
}
