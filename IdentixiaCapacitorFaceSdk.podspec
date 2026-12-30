Pod::Spec.new do |s|
  s.name = 'IdentixiaCapacitorFaceSdk'
  s.version = '2.0.4'
  s.summary = 'Identixia Face SDK for Capacitor and Ionic'
  s.homepage = 'https://identixia.com'
  s.license = { :type => 'Commercial', :file => 'LICENSE.txt' }
  s.author = { 'Identixia' => 'contact@identixia.com' }
  s.source = { :path => '.' }
  s.source_files = 'ios/Sources/**/*.swift'
  s.ios.deployment_target = '16.4'
  s.swift_version = '5.9'
  s.dependency 'Capacitor'
  s.vendored_frameworks = 'ios/Frameworks/IdentixiaFaceSDK.xcframework'
  s.pod_target_xcconfig = { 'DEFINES_MODULE' => 'YES' }
end
