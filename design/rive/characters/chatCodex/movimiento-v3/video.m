// Local PNG sequence to H.264, using macOS frameworks.
#import <AVFoundation/AVFoundation.h>
#import <ImageIO/ImageIO.h>
#import <unistd.h>
int main(int argc,char **argv) {@autoreleasepool {
 int fps=atoi(argv[1]), n=atoi(argv[2]), w=argc>5?atoi(argv[5]):800,h=argc>6?atoi(argv[6]):972;
 NSURL *output=[NSURL fileURLWithPath:@(argv[3])];
 NSError *error=nil;
 AVAssetWriter *writer=[[AVAssetWriter alloc] initWithURL:output fileType:AVFileTypeMPEG4 error:&error];
 if(!writer){NSLog(@"%@",error);return 1;}
 NSDictionary *settings=@{AVVideoCodecKey:AVVideoCodecTypeH264,AVVideoWidthKey:@(w),AVVideoHeightKey:@(h),AVVideoCompressionPropertiesKey:@{AVVideoAverageBitRateKey:@(fps*175000),AVVideoMaxKeyFrameIntervalKey:@(fps)}};
 AVAssetWriterInput *input=[AVAssetWriterInput assetWriterInputWithMediaType:AVMediaTypeVideo outputSettings:settings];
 AVAssetWriterInputPixelBufferAdaptor *a=[AVAssetWriterInputPixelBufferAdaptor assetWriterInputPixelBufferAdaptorWithAssetWriterInput:input sourcePixelBufferAttributes:@{(id)kCVPixelBufferPixelFormatTypeKey:@(kCVPixelFormatType_32BGRA),(id)kCVPixelBufferWidthKey:@(w),(id)kCVPixelBufferHeightKey:@(h)}];
 [writer addInput:input];
 [writer startWriting];[writer startSessionAtSourceTime:kCMTimeZero];
 CGColorSpaceRef color=CGColorSpaceCreateDeviceRGB();
 for(int i=0;i<n;i++) @autoreleasepool {
  if(writer.status!=AVAssetWriterStatusWriting){NSLog(@"%@",writer.error);return 2;}
  while(!input.readyForMoreMediaData && writer.status==AVAssetWriterStatusWriting)usleep(1000);
  NSString *path=[NSString stringWithFormat:@"pruebas/%@/%03d.png",argc>4?@(argv[4]):@"tomas",i];
  CGImageSourceRef src=CGImageSourceCreateWithURL((__bridge CFURLRef)[NSURL fileURLWithPath:path],NULL);
  if(!src)return 3;
  CGImageRef im=CGImageSourceCreateImageAtIndex(src,0,NULL);
  CVPixelBufferRef b=NULL;
  if(CVPixelBufferPoolCreatePixelBuffer(NULL,a.pixelBufferPool,&b)!=kCVReturnSuccess)return 4;
  CVPixelBufferLockBaseAddress(b,0);
  CGContextRef c=CGBitmapContextCreate(CVPixelBufferGetBaseAddress(b),w,h,8,CVPixelBufferGetBytesPerRow(b),color,kCGImageAlphaPremultipliedFirst|kCGBitmapByteOrder32Little);
  CGContextDrawImage(c,CGRectMake(0,0,w,h),im);
  CGContextRelease(c);CVPixelBufferUnlockBaseAddress(b,0);
  if(![a appendPixelBuffer:b withPresentationTime:CMTimeMake(i,fps)]){NSLog(@"%@",writer.error);return 5;}
  CVPixelBufferRelease(b);CGImageRelease(im);CFRelease(src);
 }
 [input markAsFinished];[writer endSessionAtSourceTime:CMTimeMake(n,fps)];
 dispatch_semaphore_t done=dispatch_semaphore_create(0);
 [writer finishWritingWithCompletionHandler:^{dispatch_semaphore_signal(done);}];
 dispatch_semaphore_wait(done,DISPATCH_TIME_FOREVER);
 if(writer.error){NSLog(@"%@",writer.error);return 6;}
 return 0;
}}
