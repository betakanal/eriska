package app.lafix.host;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public final class UpdateFile extends ContentProvider {
 public boolean onCreate(){return true;}
 private File file(Uri uri){
  if(!"/eriska.apk".equals(uri.getPath()))throw new IllegalArgumentException();
  return new File(getContext().getCacheDir(),"eriska-update.apk");
 }
 public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  if(!"r".equals(mode))throw new FileNotFoundException();
  return ParcelFileDescriptor.open(file(uri),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public Cursor query(Uri u,String[] cols,String s,String[] args,String sort){
  if(cols==null)cols=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
  MatrixCursor c=new MatrixCursor(cols);MatrixCursor.RowBuilder r=c.newRow();
  for(String k:cols){
   if(OpenableColumns.DISPLAY_NAME.equals(k))r.add("eriska.apk");
   else if(OpenableColumns.SIZE.equals(k))r.add(file(u).length());else r.add(null);
  }
  return c;
 }
 public String getType(Uri uri){return "application/vnd.android.package-archive";}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
